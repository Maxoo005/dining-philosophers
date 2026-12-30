package pl.dining.metrics;

import pl.dining.core.SimulationConfig;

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

    public SimulationResult withRun(String scenarioName, int index) {
        return new SimulationResult(strategyId, strategyName, scenarioName, index, config, durationMs, totalMeals,
                throughputPerSecond, mealsPerPhilosopher, minMeals, maxMeals, jainIndex, mealsCv, avgWaitMs,
                p50WaitMs, p95WaitMs, p99WaitMs, maxWaitMs, avgConcurrency, maxConcurrency, utilization,
                failedAttempts, safetyViolations, stallStatus, timeToStallMs, deaths, timeToFirstDeathMs);
    }
}
