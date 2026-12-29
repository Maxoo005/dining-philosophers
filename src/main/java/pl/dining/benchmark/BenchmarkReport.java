package pl.dining.benchmark;

import pl.dining.core.ThreadMode;
import pl.dining.metrics.SimulationResult;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record BenchmarkReport(BenchmarkPlan plan, List<SimulationResult> results,
                              Instant startedAt, Duration elapsed, boolean cancelled) {

    public BenchmarkReport {
        results = List.copyOf(results);
    }

    public List<SummaryRow> summary() {
        Map<GroupKey, List<SimulationResult>> groups = new LinkedHashMap<>();
        for (SimulationResult r : results) {
            groups.computeIfAbsent(GroupKey.of(r), k -> new ArrayList<>()).add(r);
        }
        return groups.values().stream().map(SummaryRow::of).toList();
    }

    private record GroupKey(String scenario, String strategy, int philosophers, ThreadMode mode) {
        static GroupKey of(SimulationResult r) {
            return new GroupKey(r.scenario(), r.strategyId(), r.philosophers(), r.config().threadMode());
        }
    }
}
