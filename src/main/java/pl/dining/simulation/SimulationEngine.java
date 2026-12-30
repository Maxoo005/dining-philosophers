package pl.dining.simulation;

import pl.dining.core.DiningStrategy;
import pl.dining.core.SimulationConfig;
import pl.dining.core.StrategyContext;
import pl.dining.core.TableState;
import pl.dining.metrics.MetricsCollector;
import pl.dining.metrics.SafetyMonitor;
import pl.dining.metrics.SimulationResult;
import pl.dining.metrics.StallStatus;
import pl.dining.strategy.StrategyType;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class SimulationEngine implements AutoCloseable {
    public enum Status { CREATED, RUNNING, STALLED, STOPPED }

    private static final Duration JOIN_TIMEOUT = Duration.ofSeconds(3);

    private final StrategyType strategyType;
    private final SimulationConfig config;
    private final TableState table;
    private final MetricsCollector metrics;
    private final SafetyMonitor safety;
    private final DiningStrategy strategy;
    private final List<Thread> threads = new ArrayList<>();
    private final CountDownLatch startGate = new CountDownLatch(1);
    private final CountDownLatch stalled = new CountDownLatch(1);

    private volatile boolean running;
    private volatile Status status = Status.CREATED;
    private volatile StallStatus stallStatus = StallStatus.NONE;
    private volatile long stallAtNanos = -1;
    private volatile long endNanos;
    private Thread watchdog;

    public SimulationEngine(StrategyType strategyType, SimulationConfig config) {
        this.strategyType = Objects.requireNonNull(strategyType, "strategyType");
        this.config = Objects.requireNonNull(config, "config");
        this.table = new TableState(config.philosophers());
        this.metrics = new MetricsCollector(config.philosophers());
        this.safety = new SafetyMonitor(config.philosophers());
        this.strategy = strategyType.create(new StrategyContext(config, table, metrics));
    }

    public synchronized void start() {
        if (status != Status.CREATED) {
            throw new IllegalStateException("Engine can be started only once (status=" + status + ")");
        }
        for (int i = 0; i < config.philosophers(); i++) {
            Philosopher p = new Philosopher(i, strategy, table, metrics, safety, config, startGate, () -> running);
            threads.add(config.threadMode().newThread("philosopher-" + i, p));
        }
        running = true;
        status = Status.RUNNING;
        threads.forEach(Thread::start);
        metrics.start(System.nanoTime());
        startGate.countDown();

        watchdog = Thread.ofPlatform().name("stall-detector").daemon(true)
                .unstarted(new StallDetector(table, metrics, config.stallTimeout(), config.timeToDie(), threads,
                        this::onStall, this::onDeath));
        watchdog.start();
    }

    private void onDeath(int philosopher, long atNanos) {
        metrics.recordDeath(philosopher, atNanos);
        threads.get(philosopher).interrupt();
    }

    private void onStall(StallStatus detected, long atNanos) {
        stallStatus = detected;
        stallAtNanos = atNanos;
        status = Status.STALLED;
        stalled.countDown();
    }

    public synchronized void stop() {
        if (status == Status.STOPPED || status == Status.CREATED) {
            status = Status.STOPPED;
            return;
        }
        running = false;
        endNanos = System.nanoTime();
        threads.forEach(Thread::interrupt);
        if (watchdog != null) {
            watchdog.interrupt();
        }
        for (Thread t : threads) {
            try {
                if (!t.join(JOIN_TIMEOUT)) {
                    throw new IllegalStateException("Thread " + t.getName() + " did not stop - strategy "
                            + strategyType + " is not interruptible");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        status = Status.STOPPED;
    }

    public SimulationResult runFor(Duration duration) throws InterruptedException {
        start();
        stalled.await(duration.toNanos(), TimeUnit.NANOSECONDS);
        stop();
        return result();
    }

    public SimulationResult result() {
        if (status != Status.STOPPED) {
            throw new IllegalStateException("Stop the engine before asking for the result");
        }
        return metrics.toResult(strategyType.name(), strategyType.displayName(), config, endNanos,
                safety.violations(), stallStatus, stallAtNanos);
    }

    public boolean awaitStall(Duration timeout) throws InterruptedException {
        return stalled.await(timeout.toNanos(), TimeUnit.NANOSECONDS);
    }

    @Override
    public void close() {
        stop();
    }

    public StrategyType strategyType() {
        return strategyType;
    }

    public SimulationConfig config() {
        return config;
    }

    public TableState table() {
        return table;
    }

    public MetricsCollector metrics() {
        return metrics;
    }

    public Status status() {
        return status;
    }

    public StallStatus stallStatus() {
        return stallStatus;
    }

    public long stallAtMillis() {
        long at = stallAtNanos;
        return at < 0 ? -1 : (at - metrics.startNanos()) / 1_000_000;
    }

    public long safetyViolations() {
        return safety.violations();
    }

    public boolean isRunning() {
        return running;
    }
}
