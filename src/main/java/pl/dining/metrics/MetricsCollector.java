package pl.dining.metrics;

import pl.dining.core.SimulationConfig;
import pl.dining.core.StrategyContext;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;

/**
 * Collects measurements from all philosopher threads with minimal interference.
 * <p>
 * Design choices worth explaining during the defence:
 * <ul>
 *   <li>Per-philosopher counters live in {@link AtomicLongArray}s. Each slot has exactly one writer
 *       (its philosopher), so there is no contention - atomics are used only for <i>visibility</i>
 *       to the GUI thread that reads them live.</li>
 *   <li>Raw waiting times go into per-philosopher {@link LongSamples} (single writer, no locks).
 *       Percentiles are computed only after all threads are joined.</li>
 *   <li>The only truly shared counter is the number of philosophers eating right now
 *       ({@link #eatingNow}); its maximum is tracked with a CAS loop
 *       ({@link AtomicInteger#accumulateAndGet}).</li>
 * </ul>
 */
public final class MetricsCollector implements StrategyContext.ContentionListener {

    private final int size;
    private final AtomicLongArray meals;
    private final AtomicLongArray totalWaitNanos;
    private final AtomicLongArray maxWaitNanos;
    private final AtomicLongArray eatNanos;
    private final AtomicLongArray failedAttempts;
    private final AtomicLongArray deathAtNanos;
    private final LongSamples[] waitSamples;
    private final AtomicInteger eatingNow = new AtomicInteger();
    private final AtomicInteger maxEatingNow = new AtomicInteger();
    private final AtomicLong lastProgressNanos = new AtomicLong();
    private volatile long startNanos;

    public MetricsCollector(int size) {
        this.size = size;
        this.meals = new AtomicLongArray(size);
        this.totalWaitNanos = new AtomicLongArray(size);
        this.maxWaitNanos = new AtomicLongArray(size);
        this.eatNanos = new AtomicLongArray(size);
        this.failedAttempts = new AtomicLongArray(size);
        this.deathAtNanos = new AtomicLongArray(size);
        this.waitSamples = new LongSamples[size];
        for (int i = 0; i < size; i++) {
            waitSamples[i] = new LongSamples();
        }
    }

    public void start(long nowNanos) {
        startNanos = nowNanos;
        lastProgressNanos.set(nowNanos);
    }

    public long startNanos() {
        return startNanos;
    }

    /** Philosopher obtained the forks after waiting {@code waitNanos}. */
    public void beginEating(int philosopher, long waitNanos, long nowNanos) {
        meals.incrementAndGet(philosopher);
        totalWaitNanos.addAndGet(philosopher, waitNanos);
        if (waitNanos > maxWaitNanos.get(philosopher)) {
            maxWaitNanos.set(philosopher, waitNanos); // single writer -> plain check-then-set is safe
        }
        waitSamples[philosopher].add(waitNanos);
        int now = eatingNow.incrementAndGet();
        maxEatingNow.accumulateAndGet(now, Math::max);
        lastProgressNanos.set(nowNanos);
    }

    /** Philosopher finished eating after {@code nanos}. */
    public void endEating(int philosopher, long nanos) {
        eatNanos.addAndGet(philosopher, nanos);
        eatingNow.decrementAndGet();
        // Finishing a meal is progress too - otherwise a meal longer than stallTimeout
        // followed by "everybody hungry" could be mistaken for a deadlock.
        lastProgressNanos.set(System.nanoTime());
    }

    public void recordDeath(int philosopher, long nowNanos) {
        deathAtNanos.compareAndSet(philosopher, 0, Math.max(1, nowNanos));
    }

    public int deaths() {
        int d = 0;
        for (int i = 0; i < size; i++) {
            if (deathAtNanos.get(i) != 0) {
                d++;
            }
        }
        return d;
    }

    @Override
    public void failedAttempt(int philosopher) {
        failedAttempts.incrementAndGet(philosopher);
    }

    public long lastProgressNanos() {
        return lastProgressNanos.get();
    }

    public long meals(int philosopher) {
        return meals.get(philosopher);
    }

    public long totalMeals() {
        long sum = 0;
        for (int i = 0; i < size; i++) {
            sum += meals.get(i);
        }
        return sum;
    }

    public int eatingNow() {
        return eatingNow.get();
    }

    /** Live view for the GUI - cheap, lock-free, may be called many times per second. */
    public LiveStats live(long nowNanos) {
        long[] m = new long[size];
        double[] avgWait = new double[size];
        double[] maxWait = new double[size];
        long[] failed = new long[size];
        for (int i = 0; i < size; i++) {
            m[i] = meals.get(i);
            avgWait[i] = m[i] == 0 ? 0 : nanosToMillis(totalWaitNanos.get(i)) / m[i];
            maxWait[i] = nanosToMillis(maxWaitNanos.get(i));
            failed[i] = failedAttempts.get(i);
        }
        double elapsedSec = Math.max(1e-9, (nowNanos - startNanos) / 1e9);
        long total = Arrays.stream(m).sum();
        return new LiveStats(m, avgWait, maxWait, failed, total, total / elapsedSec,
                Statistics.jainFairnessIndex(m), eatingNow.get(), deaths());
    }

    /**
     * Builds the final result. Must be called after all philosopher threads terminated,
     * otherwise the raw samples could still be changing.
     */
    public SimulationResult toResult(String strategyId, String strategyName, SimulationConfig config,
                                     long endNanos, long safetyViolations,
                                     StallStatus stallStatus, long stallAtNanos) {
        long durationNanos = Math.max(1, endNanos - startNanos);
        double durationSec = durationNanos / 1e9;

        long[] m = new long[size];
        long totalEat = 0;
        long totalFailed = 0;
        int deaths = 0;
        long firstDeath = Long.MAX_VALUE;
        for (int i = 0; i < size; i++) {
            m[i] = meals.get(i);
            totalEat += eatNanos.get(i);
            totalFailed += failedAttempts.get(i);
            long died = deathAtNanos.get(i);
            if (died != 0) {
                deaths++;
                firstDeath = Math.min(firstDeath, died);
            }
        }
        long total = Arrays.stream(m).sum();

        long[] waits = LongSamples.concat(waitSamples);
        Arrays.sort(waits);
        double avgConcurrency = (double) totalEat / durationNanos;
        int maxPossible = Math.max(1, size / 2);

        return new SimulationResult(
                strategyId, strategyName, "interactive", 1, config,
                Math.round(durationNanos / 1e6),
                total,
                total / durationSec,
                m,
                Statistics.min(m),
                Statistics.max(m),
                Statistics.jainFairnessIndex(m),
                Statistics.coefficientOfVariation(m),
                nanosToMillis(Statistics.mean(waits)),
                nanosToMillis(Statistics.percentileOfSorted(waits, 50)),
                nanosToMillis(Statistics.percentileOfSorted(waits, 95)),
                nanosToMillis(Statistics.percentileOfSorted(waits, 99)),
                nanosToMillis(waits.length == 0 ? 0 : waits[waits.length - 1]),
                avgConcurrency,
                maxEatingNow.get(),
                avgConcurrency / maxPossible,
                totalFailed,
                safetyViolations,
                stallStatus,
                stallAtNanos < 0 ? -1 : Math.round((stallAtNanos - startNanos) / 1e6),
                deaths,
                deaths == 0 ? -1 : Math.round((firstDeath - startNanos) / 1e6));
    }

    private static double nanosToMillis(double nanos) {
        return nanos / 1_000_000.0;
    }

    /** Snapshot of live statistics for the GUI. */
    public record LiveStats(long[] meals, double[] avgWaitMs, double[] maxWaitMs, long[] failedAttempts,
                            long totalMeals, double throughputPerSecond, double jainIndex, int eatingNow,
                            int deaths) {
    }
}
