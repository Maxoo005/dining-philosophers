package pl.dining.strategy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pl.dining.core.SimulationConfig;
import pl.dining.core.TableState;
import pl.dining.simulation.SimulationEngine;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class InterruptibilityTest {

    @ParameterizedTest(name = "{0}")
    @EnumSource(StrategyType.class)
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("stop() terminates all philosophers while they compete for forks")
    void stopsQuickly(StrategyType type) throws InterruptedException {
        SimulationConfig config = SimulationConfig.builder()
                .philosophers(6).thinkTimeMillis(0, 0).eatTimeMillis(20, 40).pickupDelayMillis(5)
                .stallTimeout(Duration.ofSeconds(5)).build();
        SimulationEngine engine = new SimulationEngine(type, config);
        engine.start();
        Thread.sleep(150);
        long t0 = System.nanoTime();
        engine.stop();
        long stopMillis = (System.nanoTime() - t0) / 1_000_000;

        assertFalse(engine.isRunning());
        assertEquals(SimulationEngine.Status.STOPPED, engine.status());
        assertFalse(stopMillis > 2_000, type + " needed " + stopMillis + " ms to stop");
        if (type != StrategyType.CHANDY_MISRA) {
            for (int f = 0; f < config.philosophers(); f++) {
                assertEquals(TableState.FREE, engine.table().forkHolder(f),
                        type + ": fork " + f + " not released after stop");
            }
        }
    }
}
