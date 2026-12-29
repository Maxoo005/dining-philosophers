package pl.dining.strategy;

import pl.dining.core.StrategyContext;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.locks.ReentrantLock;

final class TryLockBackoffStrategy extends AbstractStrategy {

    private static final long BASE_BACKOFF_NANOS = Duration.ofMillis(1).toNanos();
    private static final long MAX_BACKOFF_NANOS = Duration.ofMillis(32).toNanos();

    private final ReentrantLock[] forks;

    TryLockBackoffStrategy(StrategyContext context) {
        super(context);
        this.forks = new ReentrantLock[n];
        for (int i = 0; i < n; i++) {
            forks[i] = new ReentrantLock(config.fairLocks());
        }
    }

    @Override
    public void acquire(int p) throws InterruptedException {
        int l = left(p);
        int r = right(p);
        int attempt = 0;
        while (true) {
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
            if (forks[l].tryLock()) {
                markTaken(l, p);
                try {
                    pauseBetweenForks();
                } catch (InterruptedException e) {
                    markReleased(l);
                    forks[l].unlock();
                    throw e;
                }
                if (forks[r].tryLock()) {
                    markTaken(r, p);
                    return;
                }
                markReleased(l);
                forks[l].unlock();
            }
            context.contention().failedAttempt(p);
            backOff(attempt++);
        }
    }

    private static void backOff(int attempt) throws InterruptedException {
        long ceiling = Math.min(MAX_BACKOFF_NANOS, BASE_BACKOFF_NANOS << Math.min(attempt, 20));
        long nanos = ThreadLocalRandom.current().nextLong(ceiling + 1);
        Thread.sleep(Duration.ofNanos(nanos));
    }

    @Override
    public void release(int p) {
        int l = left(p);
        int r = right(p);
        markReleased(r);
        forks[r].unlock();
        markReleased(l);
        forks[l].unlock();
    }
}
