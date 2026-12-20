package pl.dining;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "dining.mode=none")

class DiningPhilosophersApplicationTests {
    @Test
    void contextLoads() {
    }
    @Test
    void guiModeDetection() {
        assertTrue(DiningPhilosophersApplication.isGuiMode(new String[0]));
        assertFalse(DiningPhilosophersApplication.isGuiMode(new String[]{"--dining.mode=benchmark"}));
    }
}

