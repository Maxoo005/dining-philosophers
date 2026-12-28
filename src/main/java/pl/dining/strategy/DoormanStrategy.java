package pl.dining.strategy;

import pl.dining.core.StrategyContext;

import java.util.concurrent.Semaphore;

final class DoormanStrategy extends OrderedLockStrategy {

    private final Semaphore seats;

    DoormanStrategy(StrategyContext context) {
        super(context);
        this.seats = new Semaphore(n - 1, config.fairLocks());
    }

    @Override
    public void acquire(int philosopher) throws InterruptedException {
        seats.acquire();
        try {
            super.acquire(philosopher);
        } catch (InterruptedException e) {
            seats.release();
            throw e;
        }
    }

    @Override
    public void release(int philosopher) {
        super.release(philosopher);
        seats.release();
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
