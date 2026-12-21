package pl.dining.export;

import pl.dining.benchmark.BenchmarkReport;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public interface ReportExporter {

    String format();

    List<Path> export(BenchmarkReport report, Path directory, String baseName) throws IOException;
}
