package pl.dining.strategy;

import pl.dining.core.DiningStrategy;
import pl.dining.core.Seating;
import pl.dining.core.SimulationConfig;
import pl.dining.core.StrategyContext;
import pl.dining.core.TableState;

import java.time.Duration;

abstract class AbstractStrategy implements DiningStrategy {

    protected final int n;
    protected final SimulationConfig config;
    protected final TableState table;
    protected final StrategyContext context;
    private final Duration pickupDelay;

    protected AbstractStrategy(StrategyContext context) {
        this.context = context;
        this.config = context.config();
        this.table = context.table();
        this.n = config.philosophers();
        this.pickupDelay = config.pickupDelay();
    }

    protected final int left(int philosopher) {
        return Seating.leftFork(philosopher);
    }

    protected final int right(int philosopher) {
        return Seating.rightFork(philosopher, n);
    }

    protected final void markTaken(int fork, int philosopher) {
        table.forkTaken(fork, philosopher);
    }

    protected final void markReleased(int fork) {
        table.forkReleased(fork);
    }

    protected final void pauseBetweenForks() throws InterruptedException {
        if (!pickupDelay.isZero()) {
            Thread.sleep(pickupDelay);
        }
    }
}
