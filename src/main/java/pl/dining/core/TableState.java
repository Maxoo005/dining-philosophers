package pl.dining.core;

import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.concurrent.atomic.AtomicReferenceArray;

public final class TableState {
    public static final int FREE = -1;
    private final int size;
    private final AtomicReferenceArray<PhilosopherState> states;
    private final AtomicIntegerArray forkHolder;
    private final AtomicIntegerArray forkDirty;
    private final AtomicLongArray stateSince;
    public TableState(int size) {
        this.size = size;
        this.states = new AtomicReferenceArray<>(size);
        this.forkHolder = new AtomicIntegerArray(size);
        this.forkDirty = new AtomicIntegerArray(size);
        this.stateSince = new AtomicLongArray(size);
        for (int i = 0; i < size; i++) {
            states.set(i, PhilosopherState.THINKING);
            forkHolder.set(i, FREE);
        }
    }
    public int size() {
        return size;
    }
    public void setState(int philosopher, PhilosopherState state) {
        states.set(philosopher, state);
        stateSince.set(philosopher, System.nanoTime());
    }
    public boolean compareAndSetState(int philosopher, PhilosopherState expected, PhilosopherState update) {
        if (states.compareAndSet(philosopher, expected, update)) {
            stateSince.set(philosopher, System.nanoTime());
            return true;
        }
        return false;
    }
    public long stateSinceNanos(int philosopher) {
        return stateSince.get(philosopher);
    }
    public PhilosopherState state(int philosopher) {
        return states.get(philosopher);
    }
    public void forkTaken(int fork, int philosopher) {
        forkHolder.set(fork, philosopher);
    }
    public void forkReleased(int fork) {
        forkHolder.set(fork, FREE);
    }
    public int forkHolder(int fork) {
        return forkHolder.get(fork);
    }
    public void setForkDirty(int fork, boolean dirty) {
        forkDirty.set(fork, dirty ? 1 : 0);
    }
    public boolean isForkDirty(int fork) {
        return forkDirty.get(fork) == 1;
    }
    public boolean allAliveHungry() {
        int alive = 0;
        for (int i = 0; i < size; i++) {
            PhilosopherState s = states.get(i);
            if (s == PhilosopherState.DEAD) {
                continue;
            }
            alive++;
            if (s != PhilosopherState.HUNGRY) {
                return false;
            }
        }
        return alive > 0;
    }
    public int deadCount() {
        int dead = 0;
        for (int i = 0; i < size; i++) {
            if (states.get(i) == PhilosopherState.DEAD) {
                dead++;
            }
        }
        return dead;
    }
    public TableSnapshot snapshot() {
        PhilosopherState[] s = new PhilosopherState[size];
        int[] f = new int[size];
        boolean[] dirty = new boolean[size];
        long[] since = new long[size];
        for (int i = 0; i < size; i++) {
            s[i] = states.get(i);
            f[i] = forkHolder.get(i);
            dirty[i] = forkDirty.get(i) == 1;
            since[i] = stateSince.get(i);
        }
        return new TableSnapshot(s, f, dirty, since);
    }
    public record TableSnapshot(PhilosopherState[] states, int[] forkHolders, boolean[] forkDirty,
                                long[] stateSinceNanos) {
    }
}