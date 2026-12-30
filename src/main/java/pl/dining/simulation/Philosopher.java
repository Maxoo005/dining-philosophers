package pl.dining.simulation;

import pl.dining.core.DiningStrategy;
import pl.dining.core.PhilosopherState;
import pl.dining.core.SimulationConfig;
import pl.dining.core.TableState;
import pl.dining.metrics.MetricsCollector;
import pl.dining.metrics.SafetyMonitor;

import java.time.Duration;
import java.util.SplittableRandom;
import java.util.concurrent.CountDownLatch;
import java.util.function.BooleanSupplier;

final class Philosopher implements Runnable {
    private final int id;
    private final DiningStrategy strategy;
    private final TableState table;
    private final MetricsCollector metrics;
    private final SafetyMonitor safety;
    private final SimulationConfig config;
    private final CountDownLatch startGate;
    private final BooleanSupplier running;
    private final SplittableRandom random;

    Philosopher(int id, DiningStrategy strategy, TableState table, MetricsCollector metrics,
                SafetyMonitor safety, SimulationConfig config, CountDownLatch startGate,
                BooleanSupplier running) {
        this.id = id;
        this.strategy = strategy;
        this.table = table;
        this.metrics = metrics;
        this.safety = safety;
        this.config = config;
        this.startGate = startGate;
        this.running = running;

        this.random = new SplittableRandom(config.seed() * 31 + id);
    }

    @Override
    public void run() {
        try {
            startGate.await();
            while (running.getAsBoolean()) {
                table.setState(id, PhilosopherState.THINKING);
                pause(randomBetween(config.thinkMin(), config.thinkMax()));

                table.setState(id, PhilosopherState.HUNGRY);
                long hungrySince = System.nanoTime();
                strategy.acquire(id);
                long eatingSince = System.nanoTime();

                if (!table.compareAndSetState(id, PhilosopherState.HUNGRY, PhilosopherState.EATING)) {
                    strategy.release(id);
                    return;
                }
                safety.enterEating(id);
                metrics.beginEating(id, eatingSince - hungrySince, eatingSince);
                try {
                    pause(randomBetween(config.eatMin(), config.eatMax()));
                } finally {
                    metrics.endEating(id, System.nanoTime() - eatingSince);
                    safety.exitEating(id);
                    table.setState(id, PhilosopherState.THINKING);
                    strategy.release(id);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private Duration randomBetween(Duration min, Duration max) {
        long lo = min.toNanos();
        long hi = max.toNanos();
        return hi == lo ? min : Duration.ofNanos(lo + random.nextLong(hi - lo + 1));
    }

    static void pause(Duration d) throws InterruptedException {
        if (d.isZero()) {
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
            Thread.yield();
        } else {
            Thread.sleep(d);
        }
    }
}
