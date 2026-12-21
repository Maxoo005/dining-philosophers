package pl.dining.app;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import pl.dining.benchmark.BenchmarkPlan;
import pl.dining.benchmark.BenchmarkReport;
import pl.dining.benchmark.BenchmarkRunner;

@Component
@ConditionalOnProperty(prefix = "dining", name = "mode", havingValue = "benchmark")
public class BenchmarkCommand implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BenchmarkCommand.class);

    private final BenchmarkService service;
    private final AppProperties properties;

    public BenchmarkCommand(BenchmarkService service, AppProperties properties) {
        this.service = service;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        BenchmarkPlan plan = properties.benchmark().toPlan();
        BenchmarkReport report = service.run(plan, new BenchmarkRunner(), (done, total, last) ->
                log.info("[{}/{}] {} n={} {} -> {} meals/s, Jain {}, {}", done, total,
                        last.scenario(), last.philosophers(), last.strategyName(),
                        String.format("%.1f", last.throughputPerSecond()),
                        String.format("%.3f", last.jainIndex()), last.stallStatus().label()));
        service.export(report);
    }
}
