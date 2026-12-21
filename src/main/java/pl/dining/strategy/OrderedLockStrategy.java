package pl.dining.strategy;

import pl.dining.core.StrategyContext;

import java.util.concurrent.locks.ReentrantLock;

abstract class OrderedLockStrategy extends AbstractStrategy {

    protected final ReentrantLock[] forks;

    protected OrderedLockStrategy(StrategyContext context) {
        super(context);
        this.forks = new ReentrantLock[n];
        for (int i = 0; i < n; i++) {
            forks[i] = new ReentrantLock(config.fairLocks());
        }
    }

    protected abstract int firstFork(int philosopher);

    protected abstract int secondFork(int philosopher);

    @Override
    public void acquire(int philosopher) throws InterruptedException {
        int first = firstFork(philosopher);
        int second = secondFork(philosopher);

        forks[first].lockInterruptibly();
        markTaken(first, philosopher);
        try {
            pauseBetweenForks();
            forks[second].lockInterruptibly();
            markTaken(second, philosopher);
        } catch (InterruptedException e) {
            markReleased(first);
            forks[first].unlock();
            throw e;
        }
    }

    @Override
    public void release(int philosopher) {
        int first = firstFork(philosopher);
        int second = secondFork(philosopher);
        markReleased(second);
        forks[second].unlock();
        markReleased(first);
        forks[first].unlock();
    }
}
