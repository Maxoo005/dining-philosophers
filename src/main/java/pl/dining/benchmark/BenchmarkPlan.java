package pl.dining.benchmark;

import pl.dining.core.SimulationConfig;
import pl.dining.core.ThreadMode;
import pl.dining.strategy.StrategyType;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record BenchmarkPlan(
        List<StrategyType> strategies,
        List<BenchmarkScenario> scenarios,
        List<Integer> philosopherCounts,
        List<ThreadMode> threadModes,
        int repetitions,
        int warmupRuns,
        Duration runDuration,
        Duration stallTimeout,
        boolean fairLocks,
        long baseSeed) {

    public BenchmarkPlan {
        strategies = List.copyOf(strategies);
        scenarios = List.copyOf(scenarios);
        philosopherCounts = List.copyOf(philosopherCounts);
        threadModes = List.copyOf(threadModes);
        if (strategies.isEmpty() || scenarios.isEmpty() || philosopherCounts.isEmpty() || threadModes.isEmpty()) {
            throw new IllegalArgumentException("Every dimension of the plan needs at least one value");
        }
        if (repetitions < 1) {
            throw new IllegalArgumentException("repetitions must be >= 1");
        }
        if (warmupRuns < 0) {
            throw new IllegalArgumentException("warmupRuns must be >= 0");
        }
        Objects.requireNonNull(runDuration, "runDuration");
        Objects.requireNonNull(stallTimeout, "stallTimeout");
        if (stallTimeout.compareTo(runDuration) >= 0) {
            throw new IllegalArgumentException("stallTimeout (" + stallTimeout.toMillis()
                    + " ms) must be shorter than runDuration (" + runDuration.toMillis() + " ms)");
        }
    }

    public record Run(StrategyType strategy, BenchmarkScenario scenario, SimulationConfig config, int repetition) {
    }

    public List<Run> runs() {
        List<Run> runs = new ArrayList<>();
        for (BenchmarkScenario scenario : scenarios) {
            for (int n : philosopherCounts) {
                for (ThreadMode mode : threadModes) {
                    for (StrategyType strategy : strategies) {
                        for (int rep = 1; rep <= repetitions; rep++) {
                            SimulationConfig cfg = scenario.template().toBuilder()
                                    .philosophers(n)
                                    .threadMode(mode)
                                    .stallTimeout(stallTimeout)
                                    .fairLocks(fairLocks)
                                    .seed(baseSeed + rep - 1)
                                    .build();
                            runs.add(new Run(strategy, scenario, cfg, rep));
                        }
                    }
                }
            }
        }
        return runs;
    }

    public int totalRuns() {
        return strategies.size() * scenarios.size() * philosopherCounts.size() * threadModes.size() * repetitions;
    }

    public Duration estimatedDuration() {
        return runDuration.multipliedBy((long) totalRuns() + warmupRuns);
    }

    public static BenchmarkPlan quick(List<StrategyType> strategies) {
        return new BenchmarkPlan(strategies, List.of(BenchmarkScenario.balanced()), List.of(5),
                List.of(ThreadMode.PLATFORM), 1, 0, Duration.ofMillis(300), Duration.ofMillis(150), false, 42);
    }
}
