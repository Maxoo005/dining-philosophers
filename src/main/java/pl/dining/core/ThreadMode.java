package pl.dining.core;

public enum ThreadMode {
    PLATFORM,
    VIRTUAL;
    public Thread newThread(String name, Runnable task) {
        return switch (this) {
            case PLATFORM -> Thread.ofPlatform().name(name).daemon(true).unstarted(task);
            case VIRTUAL -> Thread.ofVirtual().name(name).unstarted(task);
        };
    }
}
