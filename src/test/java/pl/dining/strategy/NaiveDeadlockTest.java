package pl.dining.strategy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import pl.dining.core.SimulationConfig;
import pl.dining.core.TableState;
import pl.dining.core.ThreadMode;
import pl.dining.metrics.SimulationResult;
import pl.dining.metrics.StallStatus;
import pl.dining.simulation.SimulationEngine;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NaiveDeadlockTest {
    private static SimulationConfig raceWindow(ThreadMode mode) {
        return SimulationConfig.builder()
                .philosophers(5)
                .thinkTimeMillis(0, 0)
                .eatTimeMillis(5, 5)
                .pickupDelayMillis(50)
                .stallTimeout(Duration.ofMillis(300))
                .threadMode(mode)
                .build();
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("naive strategy deadlocks and ThreadMXBean confirms the lock cycle")
    void naiveDeadlocks() throws InterruptedException {
        try (SimulationEngine engine = new SimulationEngine(StrategyType.NAIVE, raceWindow(ThreadMode.PLATFORM))) {
            SimulationResult r = engine.runFor(Duration.ofSeconds(5));
            assertEquals(StallStatus.DEADLOCK, r.stallStatus());
            assertTrue(r.timeToStallMs() >= 300 && r.timeToStallMs() < 5000, "stall time " + r.timeToStallMs());
            assertEquals(0, r.safetyViolations(), "deadlock is a liveness, not a safety failure");
        }
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("deadlocked threads can be stopped and leave every fork on the table")
    void deadlockedEngineStopsCleanly() throws InterruptedException {
        SimulationEngine engine = new SimulationEngine(StrategyType.NAIVE, raceWindow(ThreadMode.PLATFORM));
        engine.start();
        assertTrue(engine.awaitStall(Duration.ofSeconds(5)), "deadlock expected");
        engine.stop();
        TableState table = engine.table();
        for (int f = 0; f < table.size(); f++) {
            assertEquals(TableState.FREE, table.forkHolder(f), "fork " + f + " still held after stop");
        }
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("on virtual threads the deadlock is detected by the progress heuristic")
    void virtualThreadsStall() throws InterruptedException {
        try (SimulationEngine engine = new SimulationEngine(StrategyType.NAIVE, raceWindow(ThreadMode.VIRTUAL))) {
            SimulationResult r = engine.runFor(Duration.ofSeconds(5));
            assertTrue(r.stallStatus().isFailure(), "expected DEADLOCK or STALL but was " + r.stallStatus());
        }
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("resource hierarchy survives exactly the same schedule")
    void hierarchySurvivesTheSameRace() throws InterruptedException {
        try (SimulationEngine engine = new SimulationEngine(StrategyType.RESOURCE_HIERARCHY,
                raceWindow(ThreadMode.PLATFORM))) {
            SimulationResult r = engine.runFor(Duration.ofSeconds(1));
            assertEquals(StallStatus.NONE, r.stallStatus());
            assertTrue(r.totalMeals() > 0);
        }
    }
}
