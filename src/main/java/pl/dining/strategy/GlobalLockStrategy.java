package pl.dining.strategy;

import pl.dining.core.StrategyContext;

import java.util.concurrent.locks.ReentrantLock;

final class GlobalLockStrategy extends AbstractStrategy {

    private final ReentrantLock tableLock = new ReentrantLock(true);

    GlobalLockStrategy(StrategyContext context) {
        super(context);
    }

    @Override
    public void acquire(int p) throws InterruptedException {
        tableLock.lockInterruptibly();
        markTaken(left(p), p);
        markTaken(right(p), p);
    }

    @Override
    public void release(int p) {
        markReleased(left(p));
        markReleased(right(p));
        tableLock.unlock();
    }
}
