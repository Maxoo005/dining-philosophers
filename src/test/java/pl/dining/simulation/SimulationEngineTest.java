package pl.dining.simulation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import pl.dining.core.PhilosopherState;
import pl.dining.core.SimulationConfig;
import pl.dining.metrics.SimulationResult;
import pl.dining.strategy.StrategyType;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulationEngineTest {

    private static final SimulationConfig FAST = SimulationConfig.builder()
            .philosophers(5).thinkTimeMillis(1, 3).eatTimeMillis(1, 3).build();

    @Test
    @DisplayName("an engine is single-use and gives results only after stop")
    void lifecycle() {
        SimulationEngine engine = new SimulationEngine(StrategyType.WAITER, FAST);
        assertEquals(SimulationEngine.Status.CREATED, engine.status());
        assertThrows(IllegalStateException.class, engine::result);
        engine.start();
        assertEquals(SimulationEngine.Status.RUNNING, engine.status());
        assertThrows(IllegalStateException.class, engine::start);
        engine.stop();
        assertEquals(SimulationEngine.Status.STOPPED, engine.status());
        engine.stop();
    }

    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    @DisplayName("metrics are internally consistent")
    void metricsAreConsistent() throws InterruptedException {
        SimulationResult r;
        try (SimulationEngine engine = new SimulationEngine(StrategyType.ASYMMETRIC, FAST)) {
            r = engine.runFor(Duration.ofMillis(600));
        }
        assertTrue(r.durationMs() >= 550 && r.durationMs() < 2000, "duration " + r.durationMs());
        assertTrue(r.totalMeals() > 20);
        assertEquals(r.totalMeals() / (r.durationMs() / 1000.0), r.throughputPerSecond(), r.throughputPerSecond() * 0.02);
        assertTrue(r.p50WaitMs() <= r.p95WaitMs() && r.p95WaitMs() <= r.p99WaitMs() && r.p99WaitMs() <= r.maxWaitMs());
        assertTrue(r.jainIndex() > 0.2 && r.jainIndex() <= 1.0);
        assertTrue(r.avgConcurrency() > 0 && r.avgConcurrency() <= 2.0, "avg concurrency " + r.avgConcurrency());
        assertTrue(r.utilization() <= 1.0);
        assertEquals("interactive", r.scenario());
    }

    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    @DisplayName("philosophers move through all three states")
    void statesAreObservable() throws InterruptedException {
        boolean[] seen = new boolean[PhilosopherState.values().length];
        try (SimulationEngine engine = new SimulationEngine(StrategyType.GLOBAL_LOCK, FAST)) {
            engine.start();
            long end = System.nanoTime() + 500_000_000L;
            while (System.nanoTime() < end) {
                for (PhilosopherState s : engine.table().snapshot().states()) {
                    seen[s.ordinal()] = true;
                }
                Thread.sleep(1);
            }
        }
        for (PhilosopherState s : new PhilosopherState[]{PhilosopherState.THINKING, PhilosopherState.HUNGRY,
                PhilosopherState.EATING}) {
            assertTrue(seen[s.ordinal()], "never observed " + s);
        }
    }
}
