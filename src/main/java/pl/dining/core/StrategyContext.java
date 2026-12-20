package pl.dining.core;
import java.util.Objects;

public record StrategyContext(SimulationConfig config, TableState table, ContentionListener contention) {
    public StrategyContext {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(contention, "contention");
    }
    public int philosophers() {
        return config.philosophers();
    }
    public static StrategyContext of(SimulationConfig config) {
        return new StrategyContext(config, new TableState(config.philosophers()), ContentionListener.NONE);
    }
    @FunctionalInterface
    public interface ContentionListener {
        ContentionListener NONE = philosopher -> {
        };
        void failedAttempt(int philosopher);
    }
}