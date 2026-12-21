package pl.dining.app;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import pl.dining.benchmark.BenchmarkPlan;
import pl.dining.benchmark.BenchmarkScenario;
import pl.dining.core.ThreadMode;
import pl.dining.strategy.StrategyType;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "dining")
public record AppProperties(
        @DefaultValue("gui") Mode mode,
        @DefaultValue("results") Path outputDir,
        @DefaultValue Benchmark benchmark) {

    public enum Mode { GUI, BENCHMARK, NONE }

    public record Benchmark(
            @DefaultValue({"NAIVE", "RESOURCE_HIERARCHY", "ASYMMETRIC", "WAITER", "DOORMAN",
                    "TANENBAUM_MONITOR", "CHANDY_MISRA", "TRY_LOCK_BACKOFF", "FAIR_QUEUE", "GLOBAL_LOCK"})
            List<StrategyType> strategies,
            @DefaultValue({"low-contention", "balanced", "high-contention", "pickup-race"})
            List<String> scenarios,
            @DefaultValue({"5", "10", "20"}) List<Integer> philosophers,
            @DefaultValue("PLATFORM") List<ThreadMode> threadModes,
            @DefaultValue("5") int repetitions,
            @DefaultValue("2") int warmupRuns,
            @DefaultValue("2s") Duration runDuration,
            @DefaultValue("1s") Duration stallTimeout,
            @DefaultValue("false") boolean fairLocks,
            @DefaultValue("42") long seed,
            @DefaultValue({"xlsx", "csv"}) List<String> formats) {

        public BenchmarkPlan toPlan() {
            return new BenchmarkPlan(strategies,
                    scenarios.stream().map(BenchmarkScenario::byName).toList(),
                    philosophers, threadModes, repetitions, warmupRuns, runDuration, stallTimeout,
                    fairLocks, seed);
        }
    }
}
