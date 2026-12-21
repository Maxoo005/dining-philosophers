package pl.dining.benchmark;

import pl.dining.metrics.SimulationResult;
import pl.dining.simulation.SimulationEngine;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public final class BenchmarkRunner {

    @FunctionalInterface
    public interface ProgressListener {
        ProgressListener NONE = (done, total, last) -> {
        };

        void onRunFinished(int done, int total, SimulationResult last);
    }

    private final AtomicBoolean cancelled = new AtomicBoolean();

    public void cancel() {
        cancelled.set(true);
    }

    public BenchmarkReport run(BenchmarkPlan plan, ProgressListener listener) throws InterruptedException {
        Instant started = Instant.now();
        long t0 = System.nanoTime();
        List<BenchmarkPlan.Run> runs = plan.runs();

        warmUp(plan, runs);

        List<SimulationResult> results = new ArrayList<>(runs.size());
        int done = 0;
        for (BenchmarkPlan.Run run : runs) {
            if (cancelled.get()) {
                break;
            }
            SimulationResult result;
            try (SimulationEngine engine = new SimulationEngine(run.strategy(), run.config())) {
                result = engine.runFor(plan.runDuration());
            }
            result = result.withRun(run.scenario().name(), run.repetition());
            results.add(result);
            listener.onRunFinished(++done, runs.size(), result);
        }
        return new BenchmarkReport(plan, results, started, Duration.ofNanos(System.nanoTime() - t0), cancelled.get());
    }

    private void warmUp(BenchmarkPlan plan, List<BenchmarkPlan.Run> runs) throws InterruptedException {
        for (int i = 0; i < plan.warmupRuns() && !cancelled.get(); i++) {
            BenchmarkPlan.Run run = runs.get(i % runs.size());
            try (SimulationEngine engine = new SimulationEngine(run.strategy(), run.config())) {
                engine.runFor(plan.runDuration());
            }
        }
    }
}
