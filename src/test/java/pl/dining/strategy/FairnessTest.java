package pl.dining.strategy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pl.dining.core.SimulationConfig;
import pl.dining.metrics.SimulationResult;
import pl.dining.simulation.SimulationEngine;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

class FairnessTest {

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = StrategyType.class, names = {"CHANDY_MISRA", "FAIR_QUEUE", "GLOBAL_LOCK"})
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("starvation-free strategies keep Jain index above 0.95 under high contention")
    void starvationFreeStrategiesAreFair(StrategyType type) throws InterruptedException {
        SimulationConfig config = SimulationConfig.builder()
                .philosophers(5).thinkTimeMillis(0, 1).eatTimeMillis(2, 4)
                .stallTimeout(Duration.ofSeconds(1)).build();
        SimulationResult r;
        try (SimulationEngine engine = new SimulationEngine(type, config)) {
            r = engine.runFor(Duration.ofMillis(1500));
        }
        assertTrue(r.jainIndex() > 0.95, type + " Jain index = " + r.jainIndex());
        assertTrue(r.minMeals() > 0);
    }
}
