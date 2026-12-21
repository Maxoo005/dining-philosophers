package pl.dining.benchmark;

import pl.dining.core.SimulationConfig;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

public record BenchmarkScenario(String name, String description, SimulationConfig template) {

    public BenchmarkScenario {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(template, "template");
        description = description == null ? "" : description;
    }

    public static BenchmarkScenario lowContention() {
        return new BenchmarkScenario("low-contention",
                "think 10-20 ms, eat 1-2 ms: forks mostly free",
                SimulationConfig.builder().thinkTimeMillis(10, 20).eatTimeMillis(1, 2).build());
    }

    public static BenchmarkScenario balanced() {
        return new BenchmarkScenario("balanced",
                "think 2-6 ms, eat 2-6 ms",
                SimulationConfig.builder().thinkTimeMillis(2, 6).eatTimeMillis(2, 6).build());
    }

    public static BenchmarkScenario highContention() {
        return new BenchmarkScenario("high-contention",
                "think 0-1 ms, eat 2-4 ms: everybody constantly hungry",
                SimulationConfig.builder().thinkTimeMillis(0, 1).eatTimeMillis(2, 4).build());
    }

    public static BenchmarkScenario pickupRace() {
        return new BenchmarkScenario("pickup-race",
                "think 0-1 ms, eat 2-4 ms, 1 ms between forks: provokes deadlocks",
                SimulationConfig.builder().thinkTimeMillis(0, 1).eatTimeMillis(2, 4)
                        .pickupDelay(Duration.ofMillis(1)).build());
    }

    public static List<BenchmarkScenario> standardSet() {
        return List.of(lowContention(), balanced(), highContention(), pickupRace());
    }

    public static BenchmarkScenario byName(String name) {
        return standardSet().stream()
                .filter(s -> s.name().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown scenario '" + name
                        + "'. Known: " + standardSet().stream().map(BenchmarkScenario::name).toList()));
    }
}
