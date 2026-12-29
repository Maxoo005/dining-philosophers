package pl.dining.strategy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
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

@Tag("stress")
class StrategyStressTest {

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = StrategyType.class, names = "NAIVE", mode = EnumSource.Mode.EXCLUDE)
    @Timeout(value = 5, unit = TimeUnit.MINUTES)
    @DisplayName("hundreds of schedules without a safety violation or stall")
    void stress(StrategyType type) throws InterruptedException {
        int[] sizes = {2, 3, 4, 5, 8, 13, 32};
        for (int n : sizes) {
            for (ThreadMode mode : ThreadMode.values()) {
                for (int seed = 0; seed < 3; seed++) {
                    SimulationConfig config = SimulationConfig.builder()
                            .philosophers(n).thinkTimeMillis(0, 0).eatTimeMillis(0, 1)
                            .stallTimeout(Duration.ofSeconds(2)).threadMode(mode).seed(seed).build();
                    SimulationResult r;
                    try (SimulationEngine engine = new SimulationEngine(type, config)) {
                        r = engine.runFor(Duration.ofMillis(400));
                    }
                    String where = type + " n=" + n + " " + mode + " seed=" + seed;
                    assertEquals(0, r.safetyViolations(), where);
                    assertEquals(StallStatus.NONE, r.stallStatus(), where);
                }
            }
        }
    }
}
