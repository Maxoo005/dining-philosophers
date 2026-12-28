package pl.dining.strategy;

import pl.dining.core.StrategyContext;

final class AsymmetricStrategy extends OrderedLockStrategy {

    AsymmetricStrategy(StrategyContext context) {
        super(context);
    }

    @Override
    protected int firstFork(int philosopher) {
        return philosopher % 2 == 0 ? left(philosopher) : right(philosopher);
    }

    @Override
    protected int secondFork(int philosopher) {
        return philosopher % 2 == 0 ? right(philosopher) : left(philosopher);
    }
}
