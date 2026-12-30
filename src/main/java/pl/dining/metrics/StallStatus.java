package pl.dining.metrics;

public enum StallStatus {
    NONE("OK"),
    DEADLOCK("Deadlock"),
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
