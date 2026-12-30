package pl.dining.metrics;

import pl.dining.core.Seating;

import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicLong;

public final class SafetyMonitor {

    private static final int FREE = -1;

    private final int size;
    private final AtomicIntegerArray forkUser;
    private final AtomicLong violations = new AtomicLong();

    public SafetyMonitor(int size) {
        this.size = size;
        this.forkUser = new AtomicIntegerArray(size);
        for (int i = 0; i < size; i++) {
            forkUser.set(i, FREE);
        }
    }

    public void enterEating(int philosopher) {
        claim(Seating.leftFork(philosopher), philosopher);
        claim(Seating.rightFork(philosopher, size), philosopher);
    }

    public void exitEating(int philosopher) {
        forkUser.compareAndSet(Seating.leftFork(philosopher), philosopher, FREE);
        forkUser.compareAndSet(Seating.rightFork(philosopher, size), philosopher, FREE);
    }

    private void claim(int fork, int philosopher) {
        if (!forkUser.compareAndSet(fork, FREE, philosopher)) {
            violations.incrementAndGet();
        }
    }

    public long violations() {
        return violations.get();
    }
}
