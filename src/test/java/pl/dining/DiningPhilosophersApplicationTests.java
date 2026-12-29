package pl.dining;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import pl.dining.app.AppProperties;
import pl.dining.app.BenchmarkService;
import pl.dining.benchmark.BenchmarkPlan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "dining.mode=none")
class DiningPhilosophersApplicationTests {

    @Autowired
    BenchmarkService benchmarkService;

    @Autowired
    AppProperties properties;

    @Test
    void contextLoadsAndPropertiesBind() {
        assertNotNull(benchmarkService);
        assertEquals(AppProperties.Mode.NONE, properties.mode());
        BenchmarkPlan plan = properties.benchmark().toPlan();
        assertEquals(10, plan.strategies().size());
        assertEquals(4, plan.scenarios().size());
        assertTrue(plan.totalRuns() > 0);
    }

    @Test
    void guiModeDetection() {
        assertTrue(DiningPhilosophersApplication.isGuiMode(new String[0]));
        assertFalse(DiningPhilosophersApplication.isGuiMode(new String[]{"--dining.mode=benchmark"}));
    }
}
