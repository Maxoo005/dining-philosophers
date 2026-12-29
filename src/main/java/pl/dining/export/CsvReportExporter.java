package pl.dining.export;

import pl.dining.benchmark.BenchmarkReport;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CsvReportExporter implements ReportExporter {

    @Override
    public String format() {
        return "csv";
    }

    @Override
    public List<Path> export(BenchmarkReport report, Path directory, String baseName) throws IOException {
        Files.createDirectories(directory);
        List<Path> files = new ArrayList<>();
        for (ReportTable table : ReportTables.from(report)) {
            Path file = directory.resolve(baseName + "-" + slug(table.name()) + ".csv");
            write(table, file);
            files.add(file);
        }
        return files;
    }

    static void write(ReportTable table, Path file) throws IOException {
        try (BufferedWriter out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            out.write(String.join(",", table.headers().stream().map(CsvReportExporter::escape).toList()));
            out.newLine();
            for (List<Object> row : table.rows()) {
                out.write(String.join(",", row.stream().map(CsvReportExporter::format).toList()));
                out.newLine();
            }
        }
    }

    static String format(Object cell) {
        if (cell instanceof Double d) {
            return String.format(Locale.ROOT, "%.4f", d);
        }
        if (cell instanceof Float f) {
            return String.format(Locale.ROOT, "%.4f", f);
        }
        return escape(String.valueOf(cell));
    }

    static String escape(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }

    static String slug(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }
}
