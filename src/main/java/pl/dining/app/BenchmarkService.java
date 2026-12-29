package pl.dining.app;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pl.dining.benchmark.BenchmarkPlan;
import pl.dining.benchmark.BenchmarkReport;
import pl.dining.benchmark.BenchmarkRunner;
import pl.dining.export.ReportExporter;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

@Service
public class BenchmarkService {

    private static final Logger log = LoggerFactory.getLogger(BenchmarkService.class);
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private final List<ReportExporter> exporters;
    private final AppProperties properties;

    public BenchmarkService(List<ReportExporter> exporters, AppProperties properties) {
        this.exporters = exporters;
        this.properties = properties;
    }

    public BenchmarkReport run(BenchmarkPlan plan, BenchmarkRunner runner,
                               BenchmarkRunner.ProgressListener listener) throws InterruptedException {
        log.info("Starting benchmark: {} measured runs, estimated max {} s",
                plan.totalRuns(), plan.estimatedDuration().toSeconds());
        BenchmarkReport report = runner.run(plan, listener);
        log.info("Benchmark finished in {} s ({} runs{})", report.elapsed().toSeconds(),
                report.results().size(), report.cancelled() ? ", cancelled" : "");
        return report;
    }

    public List<Path> export(BenchmarkReport report) throws IOException {
        return export(report, properties.outputDir(), properties.benchmark().formats());
    }

    public List<Path> export(BenchmarkReport report, Path directory, Collection<String> formats) throws IOException {
        String baseName = "benchmark-" + LocalDateTime.now().format(FILE_TIME);
        List<Path> files = new ArrayList<>();
        for (ReportExporter exporter : exporters) {
            if (formats.stream().anyMatch(f -> f.toLowerCase(Locale.ROOT).equals(exporter.format()))) {
                files.addAll(exporter.export(report, directory, baseName));
            }
        }
        files.forEach(f -> log.info("Report written: {}", f.toAbsolutePath()));
        return files;
    }

    public Path outputDir() {
        return properties.outputDir();
    }
}
