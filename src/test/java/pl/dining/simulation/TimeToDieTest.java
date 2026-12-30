package pl.dining.simulation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pl.dining.core.PhilosopherState;
import pl.dining.core.SimulationConfig;
import pl.dining.core.TableState;
import pl.dining.metrics.SimulationResult;
import pl.dining.metrics.StallStatus;
import pl.dining.strategy.StrategyType;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimeToDieTest {

    private static SimulationConfig deadlockingTable(long timeToDieMillis) {
        return SimulationConfig.builder()
                .philosophers(5)
                .thinkTimeMillis(0, 0)
                .eatTimeMillis(5, 5)
                .pickupDelayMillis(50)
                .stallTimeout(Duration.ofSeconds(3))
                .timeToDieMillis(timeToDieMillis)
                .build();
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("a deadlocked philosopher starves after timeToDie")
    void deadlockKillsPhilosophers() throws InterruptedException {
        SimulationResult r;
        TableState table;
        try (SimulationEngine engine = new SimulationEngine(StrategyType.NAIVE, deadlockingTable(300))) {
            r = engine.runFor(Duration.ofMillis(1500));
            table = engine.table();
        }
        assertTrue(r.deaths() >= 1, "nobody starved");
        assertTrue(r.timeToFirstDeathMs() >= 300 && r.timeToFirstDeathMs() < 1500,
                "first death at " + r.timeToFirstDeathMs() + " ms");
        assertEquals(r.deaths(), table.deadCount());
        assertEquals(0, r.safetyViolations());
        for (int f = 0; f < table.size(); f++) {
            int holder = table.forkHolder(f);
            assertTrue(holder == TableState.FREE || table.state(holder) != PhilosopherState.DEAD,
                    "fork " + f + " is still held by dead philosopher " + holder);
        }
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("with timeToDie = 0 philosophers are immortal and the deadlock is reported instead")
    void immortalPhilosophersDeadlock() throws InterruptedException {
        SimulationConfig config = deadlockingTable(0).toBuilder().stallTimeout(Duration.ofMillis(300)).build();
        try (SimulationEngine engine = new SimulationEngine(StrategyType.NAIVE, config)) {
            SimulationResult r = engine.runFor(Duration.ofSeconds(3));
            assertEquals(0, r.deaths());
            assertEquals(-1, r.timeToFirstDeathMs());
            assertEquals(StallStatus.DEADLOCK, r.stallStatus());
        }
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("a deadlock-free strategy with a generous limit loses nobody")
    void generousLimitNobodyDies() throws InterruptedException {
        SimulationConfig config = deadlockingTable(2_000);
        try (SimulationEngine engine = new SimulationEngine(StrategyType.RESOURCE_HIERARCHY, config)) {
            SimulationResult r = engine.runFor(Duration.ofSeconds(1));
            assertEquals(0, r.deaths());
            assertTrue(r.totalMeals() > 0);
        }
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = StrategyType.class, names = "NAIVE", mode = EnumSource.Mode.EXCLUDE)
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("deaths never break safety and never block the survivors")
    void survivorsKeepEating(StrategyType type) throws InterruptedException {
        SimulationConfig config = SimulationConfig.builder()
                .philosophers(6).thinkTimeMillis(0, 1).eatTimeMillis(3, 6)
                .stallTimeout(Duration.ofMillis(600)).timeToDieMillis(8).build();
        SimulationResult r;
        TableState table;
        long t0 = System.nanoTime();
        try (SimulationEngine engine = new SimulationEngine(type, config)) {
            r = engine.runFor(Duration.ofMillis(800));
            table = engine.table();
        }
        assertTrue((System.nanoTime() - t0) / 1_000_000 < 3_000, "engine did not stop quickly");
        assertEquals(0, r.safetyViolations(), type + ": safety violated");
        assertEquals(StallStatus.NONE, r.stallStatus(), type + ": a dead philosopher blocked the survivors");
        assertEquals(r.deaths(), table.deadCount());
        if (type != StrategyType.CHANDY_MISRA) {
            for (int f = 0; f < table.size(); f++) {
                int holder = table.forkHolder(f);
                assertTrue(holder == TableState.FREE || table.state(holder) != PhilosopherState.DEAD,
                        type + ": fork " + f + " still held by dead philosopher " + holder);
            }
        }
    }
}
