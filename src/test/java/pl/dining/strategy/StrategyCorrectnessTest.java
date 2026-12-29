package pl.dining.strategy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pl.dining.core.SimulationConfig;
import pl.dining.core.ThreadMode;
import pl.dining.metrics.SimulationResult;
import pl.dining.metrics.StallStatus;
import pl.dining.simulation.SimulationEngine;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StrategyCorrectnessTest {

    private static SimulationResult run(StrategyType type, SimulationConfig config) throws InterruptedException {
        try (SimulationEngine engine = new SimulationEngine(type, config)) {
            return engine.runFor(Duration.ofMillis(800));
        }
    }

    private static SimulationConfig harsh(int n, ThreadMode mode, boolean fair) {
        return SimulationConfig.builder()
                .philosophers(n)
                .thinkTimeMillis(0, 1)
                .eatTimeMillis(1, 2)
                .pickupDelayMillis(1)
                .stallTimeout(Duration.ofMillis(600))
                .threadMode(mode)
                .fairLocks(fair)
                .build();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = StrategyType.class, names = "NAIVE", mode = EnumSource.Mode.EXCLUDE)
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("safe and live with 5 philosophers under high contention")
    void safeAndLiveFivePhilosophers(StrategyType type) throws InterruptedException {
        SimulationResult r = run(type, harsh(5, ThreadMode.PLATFORM, false));
        assertContract(type, r);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = StrategyType.class, names = "NAIVE", mode = EnumSource.Mode.EXCLUDE)
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("works for the smallest table (2 philosophers share both forks)")
    void twoPhilosophers(StrategyType type) throws InterruptedException {
        SimulationResult r = run(type, harsh(2, ThreadMode.PLATFORM, false));
        assertContract(type, r);
        assertEquals(1, r.maxConcurrency(), "with two philosophers only one can eat at a time");
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = StrategyType.class, names = "NAIVE", mode = EnumSource.Mode.EXCLUDE)
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("safe and live on virtual threads with fair locks, odd table size")
    void virtualThreadsFairLocks(StrategyType type) throws InterruptedException {
        SimulationResult r = run(type, harsh(7, ThreadMode.VIRTUAL, true));
        assertContract(type, r);
    }

    private static void assertContract(StrategyType type, SimulationResult r) {
        assertEquals(0, r.safetyViolations(), type + ": neighbours ate at the same time");
        assertEquals(StallStatus.NONE, r.stallStatus(), type + ": unexpected stall");
        assertTrue(r.minMeals() > 0, type + ": some philosopher never ate " + java.util.Arrays.toString(r.mealsPerPhilosopher()));
        assertTrue(r.maxConcurrency() <= r.philosophers() / 2,
                type + ": more philosophers ate at once than forks allow: " + r.maxConcurrency());
        assertEquals(r.totalMeals(), java.util.Arrays.stream(r.mealsPerPhilosopher()).sum());
    }
}
