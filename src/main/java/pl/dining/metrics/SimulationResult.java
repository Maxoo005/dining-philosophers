package pl.dining.metrics;

import pl.dining.core.SimulationConfig;

/**
 * Everything measured during one simulation run. Immutable, safe to share between threads,
 * exported 1:1 as a row of the "Runs" sheet.
 *
 * @param strategyId          stable identifier of the algorithm (enum name)
 * @param strategyName        human readable name
 * @param scenario            name of the benchmark scenario (or "interactive")
 * @param runIndex            repetition number within a benchmark (1-based)
 * @param config              parameters of the run
 * @param durationMs          real wall-clock duration of the run
 * @param totalMeals          meals eaten by all philosophers together
 * @param throughputPerSecond totalMeals / duration
 * @param mealsPerPhilosopher meals of each philosopher (index = philosopher id)
 * @param minMeals            the unluckiest philosopher
 * @param maxMeals            the luckiest philosopher
 * @param jainIndex           Jain's fairness index of meals, 1/n .. 1
 * @param mealsCv             coefficient of variation of meals (0 = perfectly fair)
 * @param avgWaitMs           mean time from HUNGRY to EATING
 * @param p50WaitMs           median waiting time
 * @param p95WaitMs           95th percentile of waiting time
 * @param p99WaitMs           99th percentile of waiting time
 * @param maxWaitMs           longest single wait (starvation indicator)
 * @param avgConcurrency      average number of philosophers eating at the same time
 * @param maxConcurrency      maximal number of philosophers eating at the same time
 * @param utilization         avgConcurrency / floor(n/2) - 1.0 means the theoretical optimum
 * @param failedAttempts      unsuccessful attempts to grab forks (try-lock strategies)
 * @param safetyViolations    times two neighbours were caught eating together (must be 0)
 * @param stallStatus         deadlock / stall detection result
 * @param timeToStallMs       when the stall was detected, -1 if never
 */
public record SimulationResult(
        String strategyId,
        String strategyName,
        String scenario,
        int runIndex,
        SimulationConfig config,
        long durationMs,
        long totalMeals,
        double throughputPerSecond,
        long[] mealsPerPhilosopher,
        long minMeals,
        long maxMeals,
        double jainIndex,
        double mealsCv,
        double avgWaitMs,
        double p50WaitMs,
        double p95WaitMs,
        double p99WaitMs,
        double maxWaitMs,
        double avgConcurrency,
        int maxConcurrency,
        double utilization,
        long failedAttempts,
        long safetyViolations,
        StallStatus stallStatus,
        long timeToStallMs,
        int deaths,
        long timeToFirstDeathMs) {

    public int philosophers() {
        return config.philosophers();
    }

    /** Returns a copy with benchmark bookkeeping filled in. */
    public SimulationResult withRun(String scenarioName, int index) {
        return new SimulationResult(strategyId, strategyName, scenarioName, index, config, durationMs, totalMeals,
                throughputPerSecond, mealsPerPhilosopher, minMeals, maxMeals, jainIndex, mealsCv, avgWaitMs,
                p50WaitMs, p95WaitMs, p99WaitMs, maxWaitMs, avgConcurrency, maxConcurrency, utilization,
                failedAttempts, safetyViolations, stallStatus, timeToStallMs, deaths, timeToFirstDeathMs);
    }
}
