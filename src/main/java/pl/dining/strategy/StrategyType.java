package pl.dining.strategy;

import pl.dining.core.DiningStrategy;
import pl.dining.core.StrategyContext;

import java.util.function.Function;

public enum StrategyType {

    NAIVE("Naive (left, then right)",
            "Everybody takes the left fork, then the right one. Deadlocks when all take the left fork "
                    + "at once. Negative baseline.",
            "ReentrantLock per fork",
            "none",
            Guarantee.NO, Guarantee.NO,
            NaiveStrategy::new),

    RESOURCE_HIERARCHY("Resource hierarchy (Dijkstra)",
            "Forks are numbered; always take the lower-numbered fork first. A global lock order "
                    + "makes a cycle of waits impossible.",
            "ReentrantLock per fork",
            "circular wait",
            Guarantee.YES, Guarantee.CONDITIONAL,
            ResourceHierarchyStrategy::new),

    ASYMMETRIC("Asymmetric (odd/even)",
            "Even philosophers start with the left fork, odd ones with the right fork. Alternating "
                    + "directions break the cycle and spread contention evenly.",
            "ReentrantLock per fork",
            "circular wait",
            Guarantee.YES, Guarantee.CONDITIONAL,
            AsymmetricStrategy::new),

    WAITER("Waiter / arbitrator",
            "A central waiter grants both forks at once or none (lock + condition, signalAll). "
                    + "Nobody holds one fork while waiting.",
            "ReentrantLock + Condition",
            "hold and wait",
            Guarantee.YES, Guarantee.NO,
            WaiterStrategy::new),

    DOORMAN("Doorman (semaphore N-1)",
            "A counting semaphore admits at most N-1 philosophers to the table, so at least one of "
                    + "them can always get both forks (pigeonhole principle).",
            "Semaphore + ReentrantLock per fork",
            "circular wait (cannot include all N)",
            Guarantee.YES, Guarantee.CONDITIONAL,
            DoormanStrategy::new),

    TANENBAUM_MONITOR("Monitor with states (Tanenbaum)",
            "A monitor tracks THINKING/HUNGRY/EATING; a hungry philosopher eats when no neighbour "
                    + "eats. One condition per philosopher - precise wake-ups.",
            "ReentrantLock + Condition[]",
            "hold and wait",
            Guarantee.YES, Guarantee.NO,
            TanenbaumMonitorStrategy::new),

    CHANDY_MISRA("Chandy-Misra (clean/dirty forks)",
            "Forks are owned and clean or dirty. Dirty forks must be handed over on request, clean "
                    + "ones are kept. After eating both forks get dirty - priority passes to neighbours.",
            "synchronized + wait/notifyAll per fork",
            "circular wait (acyclic priority graph)",
            Guarantee.YES, Guarantee.YES,
            ChandyMisraStrategy::new),

    TRY_LOCK_BACKOFF("tryLock + random back-off",
            "Grab the left fork, try the right one; on failure release and retry after a random "
                    + "exponential back-off. No deadlock, but livelock is possible in theory.",
            "ReentrantLock.tryLock",
            "hold and wait + no preemption",
            Guarantee.PROBABILISTIC, Guarantee.NO,
            TryLockBackoffStrategy::new),

    FAIR_QUEUE("Fair FIFO waiter",
            "Waiter with a FIFO queue: you may eat only if your forks are free and no neighbour "
                    + "queued before you. Bounded waiting - starvation-free.",
            "ReentrantLock + Condition + Deque",
            "hold and wait",
            Guarantee.YES, Guarantee.YES,
            FairQueueStrategy::new),

    GLOBAL_LOCK("Global lock (one at a time)",
            "A single fair lock for the whole table. Trivially correct and fair, but only one "
                    + "philosopher eats at a time. Positive baseline.",
            "fair ReentrantLock",
            "circular wait (single resource)",
            Guarantee.YES, Guarantee.YES,
            GlobalLockStrategy::new);

    private final String displayName;
    private final String description;
    private final String mechanism;
    private final String brokenCondition;
    private final Guarantee deadlockFree;
    private final Guarantee starvationFree;
    private final Function<StrategyContext, DiningStrategy> factory;

    StrategyType(String displayName, String description, String mechanism, String brokenCondition,
                 Guarantee deadlockFree, Guarantee starvationFree,
                 Function<StrategyContext, DiningStrategy> factory) {
        this.displayName = displayName;
        this.description = description;
        this.mechanism = mechanism;
        this.brokenCondition = brokenCondition;
        this.deadlockFree = deadlockFree;
        this.starvationFree = starvationFree;
        this.factory = factory;
    }

    public DiningStrategy create(StrategyContext context) {
        return factory.apply(context);
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }

    public String mechanism() {
        return mechanism;
    }

    public String brokenCondition() {
        return brokenCondition;
    }

    public Guarantee deadlockFree() {
        return deadlockFree;
    }

    public Guarantee starvationFree() {
        return starvationFree;
    }

    public int number() {
        return ordinal() + 1;
    }

    @Override
    public String toString() {
        return number() + ". " + displayName;
    }
}
