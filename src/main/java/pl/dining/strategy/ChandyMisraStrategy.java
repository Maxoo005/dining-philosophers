package pl.dining.strategy;

import pl.dining.core.StrategyContext;

final class ChandyMisraStrategy extends AbstractStrategy {

    private static final class Fork {
        final int id;
        int owner;
        boolean dirty = true;

        Fork(int id, int owner) {
            this.id = id;
            this.owner = owner;
        }
    }

    private final Fork[] forks;
    private final boolean[] eating;

    ChandyMisraStrategy(StrategyContext context) {
        super(context);
        this.forks = new Fork[n];
        this.eating = new boolean[n];
        for (int f = 0; f < n; f++) {
            int a = (f - 1 + n) % n;
            int b = f;
            int owner = Math.min(a, b);
            forks[f] = new Fork(f, owner);
            markTaken(f, owner);
            table.setForkDirty(f, true);
        }
    }

    @Override
    public void acquire(int p) throws InterruptedException {
        Fork l = forks[left(p)];
        Fork r = forks[right(p)];
        Fork lo = l.id < r.id ? l : r;
        Fork hi = l.id < r.id ? r : l;
        try {
            while (true) {
                obtain(l, p);
                pauseBetweenForks();
                obtain(r, p);
                synchronized (lo) {
                    synchronized (hi) {
                        if (lo.owner == p && hi.owner == p) {
                            eating[p] = true;
                            return;
                        }
                    }
                }
            }
        } catch (InterruptedException e) {
            surrender(l, p);
            surrender(r, p);
            throw e;
        }
    }

    private void surrender(Fork fork, int p) {
        synchronized (fork) {
            if (fork.owner == p) {
                fork.dirty = true;
                table.setForkDirty(fork.id, true);
                fork.notifyAll();
            }
        }
    }

    private void obtain(Fork fork, int p) throws InterruptedException {
        synchronized (fork) {
            while (fork.owner != p) {
                if (fork.dirty && !eating[fork.owner]) {
                    fork.owner = p;
                    fork.dirty = false;
                    markTaken(fork.id, p);
                    table.setForkDirty(fork.id, false);
                    fork.notifyAll();
                } else {
                    fork.wait();
                }
            }
        }
    }

    @Override
    public void release(int p) {
        Fork l = forks[left(p)];
        Fork r = forks[right(p)];
        Fork lo = l.id < r.id ? l : r;
        Fork hi = l.id < r.id ? r : l;
        synchronized (lo) {
            synchronized (hi) {
                eating[p] = false;
                l.dirty = true;
                r.dirty = true;
                table.setForkDirty(l.id, true);
                table.setForkDirty(r.id, true);
                lo.notifyAll();
                hi.notifyAll();
            }
        }
    }
}
