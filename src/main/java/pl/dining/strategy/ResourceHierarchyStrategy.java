package pl.dining.strategy;

import pl.dining.core.StrategyContext;

final class ResourceHierarchyStrategy extends OrderedLockStrategy {

    ResourceHierarchyStrategy(StrategyContext context) {
        super(context);
    }

    @Override
    protected int firstFork(int philosopher) {
        return Math.min(left(philosopher), right(philosopher));
    }

    @Override
    protected int secondFork(int philosopher) {
        return Math.max(left(philosopher), right(philosopher));
    }
}
