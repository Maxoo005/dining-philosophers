package pl.dining.benchmark;

import pl.dining.core.ThreadMode;
import pl.dining.metrics.SimulationResult;
import pl.dining.metrics.Statistics;

import java.util.List;
import java.util.function.ToDoubleFunction;

public record SummaryRow(
        String scenario,
        String strategyId,
        String strategyName,
        int philosophers,
        ThreadMode threadMode,
        int runs,
        double meanThroughput,
        double sdThroughput,
        double ci95Throughput,
        double meanJain,
        double meanAvgWaitMs,
        double meanP95WaitMs,
        double worstMaxWaitMs,
        double meanConcurrency,
        double meanUtilization,
        double meanFailedAttempts,
        double stallRate,
        long safetyViolations,
        double meanDeaths) {

    public static SummaryRow of(List<SimulationResult> results) {
        SimulationResult first = results.get(0);
        double[] throughput = values(results, SimulationResult::throughputPerSecond);
        double sd = Statistics.stdDev(throughput);
        double ci = results.size() < 2 ? 0.0 : tCritical95(results.size() - 1) * sd / Math.sqrt(results.size());
        long stalls = results.stream().filter(r -> r.stallStatus().isFailure()).count();
        return new SummaryRow(
                first.scenario(),
                first.strategyId(),
                first.strategyName(),
                first.philosophers(),
                first.config().threadMode(),
                results.size(),
                Statistics.mean(throughput),
                sd,
                ci,
                Statistics.mean(values(results, SimulationResult::jainIndex)),
                Statistics.mean(values(results, SimulationResult::avgWaitMs)),
                Statistics.mean(values(results, SimulationResult::p95WaitMs)),
                results.stream().mapToDouble(SimulationResult::maxWaitMs).max().orElse(0),
                Statistics.mean(values(results, SimulationResult::avgConcurrency)),
                Statistics.mean(values(results, SimulationResult::utilization)),
                Statistics.mean(values(results, r -> r.failedAttempts())),
                (double) stalls / results.size(),
                results.stream().mapToLong(SimulationResult::safetyViolations).sum(),
                Statistics.mean(values(results, r -> r.deaths())));
    }

    private static double[] values(List<SimulationResult> results, ToDoubleFunction<SimulationResult> f) {
        return results.stream().mapToDouble(f).toArray();
    }

    static double tCritical95(int df) {
        double[] table = {12.706, 4.303, 3.182, 2.776, 2.571, 2.447, 2.365, 2.306, 2.262, 2.228,
                2.201, 2.179, 2.160, 2.145, 2.131, 2.120, 2.110, 2.101, 2.093, 2.086,
                2.080, 2.074, 2.069, 2.064, 2.060, 2.056, 2.052, 2.048, 2.045, 2.042};
        if (df < 1) {
            throw new IllegalArgumentException("df must be >= 1");
        }
        return df <= table.length ? table[df - 1] : 1.96;
    }
}
