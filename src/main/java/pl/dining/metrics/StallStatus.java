package pl.dining.metrics;

/**
 * Outcome of the progress watchdog.
 */
public enum StallStatus {
    /** The system kept making progress for the whole run. */
    NONE("OK"),
    /** The JVM found a cycle of threads waiting for each other's locks (ThreadMXBean). */
    DEADLOCK("Deadlock"),
    /**
     * Nobody ate for {@code stallTimeout} while everybody was hungry, but the JVM sees no lock
     * cycle - typical for livelock (threads busy retrying) or a deadlock on monitors/conditions
     * that the JVM cannot detect.
     */
    STALL("Stall / livelock");

    private final String label;

    StallStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean isFailure() {
        return this != NONE;
    }
}
