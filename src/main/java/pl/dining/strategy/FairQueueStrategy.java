package pl.dining.strategy;

import pl.dining.core.Seating;
import pl.dining.core.StrategyContext;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

final class FairQueueStrategy extends AbstractStrategy {

    private final ReentrantLock lock = new ReentrantLock();
    private final Condition changed = lock.newCondition();
    private final boolean[] inUse;
    private final Deque<Integer> queue = new ArrayDeque<>();

    FairQueueStrategy(StrategyContext context) {
        super(context);
        this.inUse = new boolean[n];
    }

    @Override
    public void acquire(int p) throws InterruptedException {
        lock.lockInterruptibly();
        try {
            queue.addLast(p);
            try {
                while (!canEat(p)) {
                    changed.await();
                }
            } catch (InterruptedException e) {
                queue.removeFirstOccurrence(p);
                changed.signalAll();
                throw e;
            }
            queue.removeFirstOccurrence(p);
            inUse[left(p)] = true;
            inUse[right(p)] = true;
            markTaken(left(p), p);
            markTaken(right(p), p);
        } finally {
            lock.unlock();
        }
    }

    private boolean canEat(int p) {
        if (inUse[left(p)] || inUse[right(p)]) {
            return false;
        }
        for (int q : queue) {
            if (q == p) {
                return true;
            }
            if (Seating.areNeighbours(p, q, n)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void release(int p) {
        lock.lock();
        try {
            inUse[left(p)] = false;
            inUse[right(p)] = false;
            markReleased(left(p));
            markReleased(right(p));
            changed.signalAll();
        } finally {
            lock.unlock();
        }
    }
}
