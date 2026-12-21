package pl.dining.strategy;

import pl.dining.core.StrategyContext;

final class NaiveStrategy extends OrderedLockStrategy {

    NaiveStrategy(StrategyContext context) {
        super(context);
    }

    @Override
    protected int firstFork(int philosopher) {
        return left(philosopher);
    }

    @Override
    protected int secondFork(int philosopher) {
        return right(philosopher);
    }
}
