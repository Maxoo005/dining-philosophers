package pl.dining.simulation;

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
    private final ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();

    StallDetector(TableState table, MetricsCollector metrics, Duration stallTimeout,
                  Collection<Thread> philosophers, BiConsumer<StallStatus, Long> onStall) {
        this.table = table;
        this.metrics = metrics;
        this.stallTimeout = stallTimeout;
        this.philosophers = philosophers;
        this.onStall = onStall;
    }

    @Override
    public void run() {
        long timeoutNanos = stallTimeout.toNanos();
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(POLL_INTERVAL);
                long now = System.nanoTime();
                if (table.everybodyHungry() && now - metrics.lastProgressNanos() >= timeoutNanos) {
                    onStall.accept(classify(), now);
                    return;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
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
