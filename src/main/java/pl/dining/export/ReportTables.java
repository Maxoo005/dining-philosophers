package pl.dining.export;

import pl.dining.benchmark.BenchmarkPlan;
import pl.dining.benchmark.BenchmarkReport;
import pl.dining.benchmark.BenchmarkScenario;
import pl.dining.benchmark.SummaryRow;
import pl.dining.core.SimulationConfig;
import pl.dining.core.ThreadMode;
import pl.dining.metrics.SimulationResult;
import pl.dining.strategy.StrategyType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

public final class ReportTables {

    private ReportTables() {
    }

    public static List<ReportTable> from(BenchmarkReport report) {
        List<SummaryRow> summary = report.summary();
        BenchmarkPlan plan = report.plan();
        List<ReportTable> tables = new ArrayList<>();
        tables.add(summaryTable(summary));

        int n0 = plan.philosopherCounts().get(0);
        ThreadMode mode0 = plan.threadModes().get(0);
        String suffix = " (n=" + n0 + ", " + mode0.name().toLowerCase() + ")";

        tables.add(scenarioPivot("Throughput", "Throughput by scenario" + suffix, "meals / s",
                summary, plan, n0, mode0, SummaryRow::meanThroughput));
        tables.add(scenarioPivot("Fairness", "Jain fairness index by scenario" + suffix, "Jain index (1 = fair)",
                summary, plan, n0, mode0, SummaryRow::meanJain));
        tables.add(scenarioPivot("Wait p95", "95th percentile of waiting time" + suffix, "ms",
                summary, plan, n0, mode0, SummaryRow::meanP95WaitMs));
        tables.add(scenarioPivot("Concurrency", "Average number of philosophers eating at once" + suffix,
                "philosophers", summary, plan, n0, mode0, SummaryRow::meanConcurrency));

        if (plan.philosopherCounts().size() > 1) {
            BenchmarkScenario scalabilityScenario = plan.scenarios().stream()
                    .filter(s -> s.name().equals("high-contention"))
                    .findFirst().orElse(plan.scenarios().get(0));
            tables.add(scalabilityPivot(summary, plan, scalabilityScenario.name(), mode0));
        }
        if (plan.threadModes().size() > 1) {
            tables.add(threadModePivot(summary, plan, plan.scenarios().get(0).name(), n0));
        }

        tables.add(runsTable(report.results()));
        tables.add(mealsTable(report.results()));
        tables.add(strategiesTable());
        tables.add(planTable(report));
        return tables;
    }


    public static ReportTable summaryTable(List<SummaryRow> summary) {
        List<String> headers = List.of("Scenario", "Strategy", "Philosophers", "Threads", "Runs",
                "Throughput mean [meals/s]", "Throughput SD", "Throughput CI95 ±", "Jain index",
                "Avg wait [ms]", "P95 wait [ms]", "Max wait [ms]", "Avg concurrency", "Utilization",
                "Failed attempts", "Stall rate", "Safety violations", "Deaths (mean)");
        List<List<Object>> rows = new ArrayList<>();
        for (SummaryRow s : summary) {
            rows.add(List.of(s.scenario(), s.strategyName(), s.philosophers(), s.threadMode().name(), s.runs(),
                    s.meanThroughput(), s.sdThroughput(), s.ci95Throughput(), s.meanJain(),
                    s.meanAvgWaitMs(), s.meanP95WaitMs(), s.worstMaxWaitMs(), s.meanConcurrency(),
                    s.meanUtilization(), s.meanFailedAttempts(), s.stallRate(), s.safetyViolations(),
                    s.meanDeaths()));
        }
        return new ReportTable("Summary", headers, rows);
    }

    private static ReportTable scenarioPivot(String sheet, String title, String unit, List<SummaryRow> summary,
                                             BenchmarkPlan plan, int n, ThreadMode mode,
                                             ToDoubleFunction<SummaryRow> metric) {
        List<String> headers = new ArrayList<>();
        headers.add("Strategy");
        plan.scenarios().forEach(s -> headers.add(s.name()));
        List<List<Object>> rows = new ArrayList<>();
        for (StrategyType st : plan.strategies()) {
            List<Object> row = new ArrayList<>();
            row.add(st.displayName());
            for (BenchmarkScenario sc : plan.scenarios()) {
                row.add(find(summary, sc.name(), st, n, mode).map(metric::applyAsDouble).orElse(0.0));
            }
            rows.add(row);
        }
        return new ReportTable(sheet, headers, rows, new ReportTable.ChartSpec(title, unit));
    }

    private static ReportTable scalabilityPivot(List<SummaryRow> summary, BenchmarkPlan plan, String scenario,
                                                ThreadMode mode) {
        List<String> headers = new ArrayList<>();
        headers.add("Strategy");
        plan.philosopherCounts().forEach(n -> headers.add("n=" + n));
        List<List<Object>> rows = new ArrayList<>();
        for (StrategyType st : plan.strategies()) {
            List<Object> row = new ArrayList<>();
            row.add(st.displayName());
            for (int n : plan.philosopherCounts()) {
                row.add(find(summary, scenario, st, n, mode).map(SummaryRow::meanThroughput).orElse(0.0));
            }
            rows.add(row);
        }
        return new ReportTable("Scalability", headers, rows, new ReportTable.ChartSpec(
                "Throughput vs number of philosophers (" + scenario + ")", "meals / s"));
    }

    private static ReportTable threadModePivot(List<SummaryRow> summary, BenchmarkPlan plan, String scenario, int n) {
        List<String> headers = new ArrayList<>();
        headers.add("Strategy");
        plan.threadModes().forEach(m -> headers.add(m.name().toLowerCase()));
        List<List<Object>> rows = new ArrayList<>();
        for (StrategyType st : plan.strategies()) {
            List<Object> row = new ArrayList<>();
            row.add(st.displayName());
            for (ThreadMode m : plan.threadModes()) {
                row.add(find(summary, scenario, st, n, m).map(SummaryRow::meanThroughput).orElse(0.0));
            }
            rows.add(row);
        }
        return new ReportTable("Threads", headers, rows, new ReportTable.ChartSpec(
                "Platform vs virtual threads (" + scenario + ", n=" + n + ")", "meals / s"));
    }

    private static Optional<SummaryRow> find(List<SummaryRow> summary, String scenario, StrategyType st,
                                             int n, ThreadMode mode) {
        return summary.stream()
                .filter(s -> s.scenario().equals(scenario) && s.strategyId().equals(st.name())
                        && s.philosophers() == n && s.threadMode() == mode)
                .findFirst();
    }


    static ReportTable runsTable(List<SimulationResult> results) {
        List<String> headers = List.of("Scenario", "Strategy", "Strategy id", "Run", "Philosophers", "Threads",
                "Fair locks", "Seed", "Duration [ms]", "Total meals", "Throughput [meals/s]", "Min meals",
                "Max meals", "Jain index", "Meals CV", "Avg wait [ms]", "P50 wait [ms]", "P95 wait [ms]",
                "P99 wait [ms]", "Max wait [ms]", "Avg concurrency", "Max concurrency", "Utilization",
                "Failed attempts", "Safety violations", "Stall", "Time to stall [ms]", "Time to die [ms]",
                "Deaths", "First death [ms]");
        List<List<Object>> rows = new ArrayList<>();
        for (SimulationResult r : results) {
            SimulationConfig c = r.config();
            rows.add(List.of(r.scenario(), r.strategyName(), r.strategyId(), r.runIndex(), c.philosophers(),
                    c.threadMode().name(), c.fairLocks(), c.seed(), r.durationMs(), r.totalMeals(),
                    r.throughputPerSecond(), r.minMeals(), r.maxMeals(), r.jainIndex(), r.mealsCv(),
                    r.avgWaitMs(), r.p50WaitMs(), r.p95WaitMs(), r.p99WaitMs(), r.maxWaitMs(),
                    r.avgConcurrency(), r.maxConcurrency(), r.utilization(), r.failedAttempts(),
                    r.safetyViolations(), r.stallStatus().label(), r.timeToStallMs(), c.timeToDie().toMillis(),
                    r.deaths(), r.timeToFirstDeathMs()));
        }
        return new ReportTable("Runs", headers, rows);
    }

    static ReportTable mealsTable(List<SimulationResult> results) {
        int maxN = results.stream().mapToInt(SimulationResult::philosophers).max().orElse(0);
        List<String> headers = new ArrayList<>(List.of("Scenario", "Strategy", "Run", "Philosophers", "Threads"));
        for (int i = 0; i < maxN; i++) {
            headers.add("P" + i);
        }
        List<List<Object>> rows = new ArrayList<>();
        for (SimulationResult r : results) {
            List<Object> row = new ArrayList<>(List.of(r.scenario(), r.strategyName(), r.runIndex(),
                    r.philosophers(), r.config().threadMode().name()));
            for (int i = 0; i < maxN; i++) {
                row.add(i < r.mealsPerPhilosopher().length ? (Object) r.mealsPerPhilosopher()[i] : "");
            }
            rows.add(row);
        }
        return new ReportTable("Meals per philosopher", headers, rows);
    }

    public static ReportTable strategiesTable() {
        List<String> headers = List.of("#", "Strategy", "Id", "Mechanism", "Breaks Coffman condition",
                "Deadlock-free", "Starvation-free", "Description");
        List<List<Object>> rows = new ArrayList<>();
        for (StrategyType t : StrategyType.values()) {
            rows.add(List.of(t.number(), t.displayName(), t.name(), t.mechanism(), t.brokenCondition(),
                    t.deadlockFree().label(), t.starvationFree().label(), t.description()));
        }
        return new ReportTable("Strategies", headers, rows);
    }

    static ReportTable planTable(BenchmarkReport report) {
        BenchmarkPlan p = report.plan();
        Function<List<?>, String> join = l -> String.join(", ", l.stream().map(String::valueOf).toList());
        List<List<Object>> rows = new ArrayList<>();
        rows.add(List.of("Started at", report.startedAt().toString()));
        rows.add(List.of("Elapsed [s]", report.elapsed().toMillis() / 1000.0));
        rows.add(List.of("Cancelled", report.cancelled()));
        rows.add(List.of("Strategies", join.apply(p.strategies().stream().map(StrategyType::name).toList())));
        rows.add(List.of("Philosopher counts", join.apply(p.philosopherCounts())));
        rows.add(List.of("Thread modes", join.apply(p.threadModes())));
        rows.add(List.of("Repetitions", p.repetitions()));
        rows.add(List.of("Warm-up runs", p.warmupRuns()));
        rows.add(List.of("Run duration [ms]", p.runDuration().toMillis()));
        rows.add(List.of("Stall timeout [ms]", p.stallTimeout().toMillis()));
        rows.add(List.of("Fair locks", p.fairLocks()));
        rows.add(List.of("Base seed", p.baseSeed()));
        for (BenchmarkScenario s : p.scenarios()) {
            rows.add(List.of("Scenario " + s.name(), s.description()));
        }
        rows.add(List.of("Java", System.getProperty("java.version")));
        rows.add(List.of("JVM", System.getProperty("java.vm.name")));
        rows.add(List.of("OS", System.getProperty("os.name") + " " + System.getProperty("os.arch")));
        rows.add(List.of("CPU cores", Runtime.getRuntime().availableProcessors()));
        return new ReportTable("Plan", List.of("Parameter", "Value"), rows);
    }
}
