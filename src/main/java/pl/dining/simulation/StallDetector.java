package pl.dining.simulation;

import pl.dining.core.PhilosopherState;
import pl.dining.core.TableState;
import pl.dining.metrics.MetricsCollector;
import pl.dining.metrics.StallStatus;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.time.Duration;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;

final class StallDetector implements Runnable {
    private static final Duration POLL_INTERVAL = Duration.ofMillis(25);

    private final TableState table;
    private final MetricsCollector metrics;
    private final Duration stallTimeout;
    private final Collection<Thread> philosophers;
    private final BiConsumer<StallStatus, Long> onStall;
    private final Duration timeToDie;
    private final DeathListener onDeath;
    private final ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();

    @FunctionalInterface
    interface DeathListener {
        void died(int philosopher, long atNanos);
    }

    StallDetector(TableState table, MetricsCollector metrics, Duration stallTimeout, Duration timeToDie,
                  Collection<Thread> philosophers, BiConsumer<StallStatus, Long> onStall, DeathListener onDeath) {
        this.table = table;
        this.metrics = metrics;
        this.stallTimeout = stallTimeout;
        this.timeToDie = timeToDie;
        this.philosophers = philosophers;
        this.onStall = onStall;
        this.onDeath = onDeath;
    }

    @Override
    public void run() {
        long timeoutNanos = stallTimeout.toNanos();
        long dieNanos = timeToDie.toNanos();
        boolean stallReported = false;
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(POLL_INTERVAL);
                long now = System.nanoTime();
                if (dieNanos > 0) {
                    reapStarving(now, dieNanos);
                }
                if (!stallReported && table.allAliveHungry() && now - metrics.lastProgressNanos() >= timeoutNanos) {
                    onStall.accept(classify(), now);
                    stallReported = true;
                    if (dieNanos == 0) {
                        return;
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void reapStarving(long now, long dieNanos) {
        for (int p = 0; p < table.size(); p++) {
            if (table.state(p) == PhilosopherState.HUNGRY
                    && now - table.stateSinceNanos(p) >= dieNanos
                    && table.compareAndSetState(p, PhilosopherState.HUNGRY, PhilosopherState.DEAD)) {
                onDeath.died(p, now);
            }
        }
    }

    private StallStatus classify() {
        long[] deadlocked = threadBean.findDeadlockedThreads();
        if (deadlocked == null) {
            return StallStatus.STALL;
        }
        Set<Long> ours = new HashSet<>();
        for (Thread t : philosophers) {
            ours.add(t.threadId());
        }
        for (long id : deadlocked) {
            if (ours.contains(id)) {
                return StallStatus.DEADLOCK;
            }
        }
        return StallStatus.STALL;
    }
}
