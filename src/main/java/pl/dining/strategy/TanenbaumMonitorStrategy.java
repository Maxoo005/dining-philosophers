package pl.dining.strategy;

import pl.dining.core.StrategyContext;

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

final class TanenbaumMonitorStrategy extends AbstractStrategy {

    private enum S { THINKING, HUNGRY, EATING }

    private final ReentrantLock monitor;
    private final Condition[] self;
    private final S[] state;

    TanenbaumMonitorStrategy(StrategyContext context) {
        super(context);
        this.monitor = new ReentrantLock(config.fairLocks());
        this.self = new Condition[n];
        this.state = new S[n];
        for (int i = 0; i < n; i++) {
            self[i] = monitor.newCondition();
            state[i] = S.THINKING;
        }
    }

    @Override
    public void acquire(int i) throws InterruptedException {
        monitor.lockInterruptibly();
        try {
            state[i] = S.HUNGRY;
            test(i);
            while (state[i] != S.EATING) {
                self[i].await();
            }
        } catch (InterruptedException e) {
            if (state[i] == S.EATING) {
                putDown(i);
            } else {
                state[i] = S.THINKING;
            }
            throw e;
        } finally {
            monitor.unlock();
        }
    }

    @Override
    public void release(int i) {
        monitor.lock();
        try {
            putDown(i);
        } finally {
            monitor.unlock();
        }
    }

    private void putDown(int i) {
        state[i] = S.THINKING;
        markReleased(left(i));
        markReleased(right(i));
        test(leftNeighbour(i));
        test(rightNeighbour(i));
    }

    private void test(int k) {
        if (state[k] == S.HUNGRY
                && state[leftNeighbour(k)] != S.EATING
                && state[rightNeighbour(k)] != S.EATING) {
            state[k] = S.EATING;
            markTaken(left(k), k);
            markTaken(right(k), k);
            self[k].signal();
        }
    }

    private int leftNeighbour(int i) {
        return (i - 1 + n) % n;
    }

    private int rightNeighbour(int i) {
        return (i + 1) % n;
    }
}
