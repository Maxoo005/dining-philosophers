package pl.dining.metrics;

import pl.dining.core.Seating;

import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Independent referee that checks the most important invariant of the problem:
 * <b>a fork is used by at most one eating philosopher at a time</b>.
 * <p>
 * It does not trust the strategy - it keeps its own record of fork usage built with
 * compare-and-set. If a buggy strategy ever lets two neighbours eat simultaneously, the CAS fails
 * and a violation is counted. Tests assert that the counter stays at zero.
 */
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

    /** Must be called right after the strategy granted the forks. */
    public void enterEating(int philosopher) {
        claim(Seating.leftFork(philosopher), philosopher);
        claim(Seating.rightFork(philosopher, size), philosopher);
    }

    /** Must be called right before the strategy releases the forks. */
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
