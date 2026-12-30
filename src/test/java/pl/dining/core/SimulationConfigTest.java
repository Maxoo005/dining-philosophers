package pl.dining.core;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulationConfigTest {
    @Test
    @DisplayName("defaults are valid and describe five philosophers")
    void defaultsAreValid() {
        SimulationConfig c = SimulationConfig.defaults();
        assertEquals(5, c.philosophers());
        assertEquals(ThreadMode.PLATFORM, c.threadMode());
    }
    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 1, 65, 1000})
    @DisplayName("rejects philosopher counts outside [2, 64]")
    void rejectsInvalidPhilosopherCount(int n) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> SimulationConfig.builder().philosophers(n).build());
        assertTrue(ex.getMessage().contains("philosophers"));
    }
    @Test
    @DisplayName("rejects min > max and negative durations")
    void rejectsInvalidDurations() {
        assertThrows(IllegalArgumentException.class,
                () -> SimulationConfig.builder().thinkTimeMillis(10, 5).build());
        assertThrows(IllegalArgumentException.class,
                () -> SimulationConfig.builder().eatTime(Duration.ofMillis(-1),
                        Duration.ofMillis(5)).build());
        assertThrows(IllegalArgumentException.class,
                () -> SimulationConfig.builder().pickupDelay(Duration.ofMillis(-3)).build());
        assertThrows(IllegalArgumentException.class,
                () -> SimulationConfig.builder().stallTimeout(Duration.ZERO).build());
        assertThrows(IllegalArgumentException.class,
                () -> SimulationConfig.builder().timeToDieMillis(-1).build());
    }

    @Test
    @DisplayName("philosophers are immortal unless timeToDie is set")
    void immortalByDefault() {
        assertTrue(!SimulationConfig.defaults().mortal());
        assertTrue(SimulationConfig.builder().timeToDieMillis(500).build().mortal());
    }
    @Test
    @DisplayName("toBuilder copies every field")
    void toBuilderRoundTrip() {
        SimulationConfig original = SimulationConfig.builder()
                .philosophers(7).thinkTimeMillis(1, 2).eatTimeMillis(3, 4).pickupDelayMillis(5)
                .stallTimeout(Duration.ofSeconds(9)).timeToDieMillis(1500).threadMode(ThreadMode.VIRTUAL).fairLocks(true).seed(99)
                .build();
        assertEquals(original, original.toBuilder().build());
    }
}