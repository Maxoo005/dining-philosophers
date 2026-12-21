package pl.dining.export;

import java.util.List;
import java.util.Objects;

public record ReportTable(String name, List<String> headers, List<List<Object>> rows, ChartSpec chart) {

    public ReportTable {
        Objects.requireNonNull(name, "name");
        int columns = headers.size();
        headers = List.copyOf(headers);
        rows = rows.stream().map(r -> {
            if (r.size() != columns) {
                throw new IllegalArgumentException("Row has " + r.size() + " cells, expected " + columns
                        + " in table " + name);
            }
            return List.copyOf(r);
        }).toList();
    }

    public ReportTable(String name, List<String> headers, List<List<Object>> rows) {
        this(name, headers, rows, null);
    }

    public boolean hasChart() {
        return chart != null;
    }

    public record ChartSpec(String title, String axisTitleY) {
    }
}
