package pl.dining.benchmark;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import pl.dining.core.ThreadMode;
import pl.dining.metrics.SimulationResult;
import pl.dining.metrics.StallStatus;
import pl.dining.strategy.StrategyType;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BenchmarkTest {

    @Test
    @DisplayName("plan expands to the full factorial design with per-repetition seeds")
    void planExpansion() {
        BenchmarkPlan plan = new BenchmarkPlan(
                List.of(StrategyType.WAITER, StrategyType.ASYMMETRIC),
                List.of(BenchmarkScenario.balanced(), BenchmarkScenario.highContention()),
                List.of(3, 5, 8),
                List.of(ThreadMode.PLATFORM, ThreadMode.VIRTUAL),
                4, 0, Duration.ofMillis(100), Duration.ofMillis(50), false, 100);
        List<BenchmarkPlan.Run> runs = plan.runs();
        assertEquals(2 * 2 * 3 * 2 * 4, runs.size());
        assertEquals(plan.totalRuns(), runs.size());
        assertEquals(100, runs.get(0).config().seed());
        assertEquals(103, runs.get(3).config().seed());
        assertEquals(4, runs.get(3).repetition());
    }

    @Test
    @DisplayName("invalid plans are rejected")
    void invalidPlans() {
        assertThrows(IllegalArgumentException.class, () -> new BenchmarkPlan(List.of(),
                List.of(BenchmarkScenario.balanced()), List.of(5), List.of(ThreadMode.PLATFORM),
                1, 0, Duration.ofMillis(100), Duration.ofMillis(100), false, 1));
        assertThrows(IllegalArgumentException.class, () -> BenchmarkScenario.byName("nope"));
        IllegalArgumentException tooLong = assertThrows(IllegalArgumentException.class, () -> new BenchmarkPlan(
                List.of(StrategyType.NAIVE), List.of(BenchmarkScenario.balanced()), List.of(5),
                List.of(ThreadMode.PLATFORM), 1, 0, Duration.ofMillis(500), Duration.ofMillis(800), false, 1));
        assertTrue(tooLong.getMessage().contains("stallTimeout"));
    }

    @Test
    @Timeout(value = 20, unit = TimeUnit.SECONDS)
    @DisplayName("runner executes every run, reports progress and aggregates repetitions")
    void runnerAndSummary() throws InterruptedException {
        BenchmarkPlan plan = new BenchmarkPlan(List.of(StrategyType.NAIVE, StrategyType.FAIR_QUEUE),
                List.of(BenchmarkScenario.pickupRace()), List.of(5), List.of(ThreadMode.PLATFORM),
                2, 1, Duration.ofMillis(400), Duration.ofMillis(200), false, 7);
        AtomicInteger progress = new AtomicInteger();
        BenchmarkReport report = new BenchmarkRunner().run(plan, (done, total, last) -> progress.set(done));

        assertEquals(4, report.results().size());
        assertEquals(4, progress.get());
        List<SummaryRow> summary = report.summary();
        assertEquals(2, summary.size());
        SummaryRow fair = summary.stream().filter(s -> s.strategyId().equals("FAIR_QUEUE")).findFirst().orElseThrow();
        assertEquals(2, fair.runs());
        assertEquals(0.0, fair.stallRate());
        for (SimulationResult r : report.results()) {
            assertEquals("pickup-race", r.scenario());
            assertTrue(r.runIndex() == 1 || r.runIndex() == 2);
            assertEquals(0, r.safetyViolations());
            if (r.strategyId().equals("FAIR_QUEUE")) {
                assertEquals(StallStatus.NONE, r.stallStatus());
            }
        }
    }

    @Test
    @DisplayName("t critical values for the 95% confidence interval")
    void tCritical() {
        assertEquals(12.706, SummaryRow.tCritical95(1), 1e-9);
        assertEquals(2.776, SummaryRow.tCritical95(4), 1e-9);
        assertEquals(1.96, SummaryRow.tCritical95(500), 1e-9);
    }
}
