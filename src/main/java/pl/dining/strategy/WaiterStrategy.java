package pl.dining.strategy;

import pl.dining.core.StrategyContext;

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

final class WaiterStrategy extends AbstractStrategy {

    private final ReentrantLock waiter;
    private final Condition forksReleased;
    private final boolean[] inUse;

    WaiterStrategy(StrategyContext context) {
        super(context);
        this.waiter = new ReentrantLock(config.fairLocks());
        this.forksReleased = waiter.newCondition();
        this.inUse = new boolean[n];
    }

    @Override
    public void acquire(int philosopher) throws InterruptedException {
        int l = left(philosopher);
        int r = right(philosopher);
        waiter.lockInterruptibly();
        try {
            while (inUse[l] || inUse[r]) {
                forksReleased.await();
            }
            inUse[l] = true;
            inUse[r] = true;
            markTaken(l, philosopher);
            markTaken(r, philosopher);
        } finally {
            waiter.unlock();
        }
    }

    @Override
    public void release(int philosopher) {
        int l = left(philosopher);
        int r = right(philosopher);
        waiter.lock();
        try {
            inUse[l] = false;
            inUse[r] = false;
            markReleased(l);
            markReleased(r);
            forksReleased.signalAll();
        } finally {
            waiter.unlock();
        }
    }
}
