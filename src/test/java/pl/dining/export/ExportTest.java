package pl.dining.export;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pl.dining.benchmark.BenchmarkPlan;
import pl.dining.benchmark.BenchmarkReport;
import pl.dining.benchmark.BenchmarkRunner;
import pl.dining.benchmark.BenchmarkScenario;
import pl.dining.core.ThreadMode;
import pl.dining.strategy.StrategyType;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExportTest {

    private static BenchmarkReport report;

    @BeforeAll
    static void runTinyBenchmark() throws InterruptedException {
        BenchmarkPlan plan = new BenchmarkPlan(List.of(StrategyType.WAITER, StrategyType.CHANDY_MISRA),
                List.of(BenchmarkScenario.balanced(), BenchmarkScenario.highContention()),
                List.of(3, 5), List.of(ThreadMode.PLATFORM, ThreadMode.VIRTUAL),
                1, 0, Duration.ofMillis(150), Duration.ofMillis(100), false, 1);
        report = new BenchmarkRunner().run(plan, (d, t, r) -> {
        });
    }

    @Test
    @DisplayName("report contains summary, pivots, raw data and metadata tables")
    void tables() {
        List<ReportTable> tables = ReportTables.from(report);
        List<String> names = tables.stream().map(ReportTable::name).toList();
        assertEquals(List.of("Summary", "Throughput", "Fairness", "Wait p95", "Concurrency", "Scalability",
                "Threads", "Runs", "Meals per philosopher", "Strategies", "Plan"), names);
        ReportTable runs = tables.get(names.indexOf("Runs"));
        assertEquals(report.results().size(), runs.rows().size());
        ReportTable throughput = tables.get(names.indexOf("Throughput"));
        assertEquals(List.of("Strategy", "balanced", "high-contention"), throughput.headers());
        assertTrue(throughput.hasChart());
        assertEquals(StrategyType.values().length, ReportTables.strategiesTable().rows().size());
    }

    @Test
    @DisplayName("CSV escaping follows RFC 4180")
    void csvEscaping() {
        assertEquals("plain", CsvReportExporter.escape("plain"));
        assertEquals("\"a,b\"", CsvReportExporter.escape("a,b"));
        assertEquals("\"say \"\"hi\"\"\"", CsvReportExporter.escape("say \"hi\""));
        assertEquals("0.5000", CsvReportExporter.format(0.5));
        assertEquals("wait-p95", CsvReportExporter.slug("Wait p95"));
    }

    @Test
    @DisplayName("CSV exporter writes one file per table with a header row")
    void csvFiles(@TempDir Path dir) throws Exception {
        List<Path> files = new CsvReportExporter().export(report, dir, "test");
        assertEquals(ReportTables.from(report).size(), files.size());
        Path runs = dir.resolve("test-runs.csv");
        List<String> lines = Files.readAllLines(runs);
        assertEquals(report.results().size() + 1, lines.size());
        assertTrue(lines.get(0).startsWith("Scenario,Strategy,Strategy id,Run"));
    }
}
