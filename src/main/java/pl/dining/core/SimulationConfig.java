package pl.dining.core;
import java.time.Duration;
import java.util.Objects;

public record SimulationConfig(
        int philosophers,
        Duration thinkMin,
        Duration thinkMax,
        Duration eatMin,
        Duration eatMax,
        Duration pickupDelay,
        Duration stallTimeout,
        Duration timeToDie,
        ThreadMode threadMode,
        boolean fairLocks,
        long seed) {
    public static final int MIN_PHILOSOPHERS = 2;
    public static final int MAX_PHILOSOPHERS = 64;

    public SimulationConfig {
        if (philosophers < MIN_PHILOSOPHERS || philosophers > MAX_PHILOSOPHERS) {
            throw new IllegalArgumentException(
                    "philosophers must be in [" + MIN_PHILOSOPHERS + ", " + MAX_PHILOSOPHERS + "] but was "
                            + philosophers);
        }
        requireRange("think", thinkMin, thinkMax);
        requireRange("eat", eatMin, eatMax);
        requireNonNegative("pickupDelay", pickupDelay);
        requireNonNegative("stallTimeout", stallTimeout);
        if (stallTimeout.isZero()) {
            throw new IllegalArgumentException("stallTimeout must be positive");
        }
        requireNonNegative("timeToDie", timeToDie);
        Objects.requireNonNull(threadMode, "threadMode");
    }
    private static void requireRange(String name, Duration min, Duration max) {
        requireNonNegative(name + "Min", min);
        requireNonNegative(name + "Max", max);
        if (min.compareTo(max) > 0) {
            throw new IllegalArgumentException(name + "Min (" + min + ") > " + name + "Max (" + max + ")");
        }
    }
    private static void requireNonNegative(String name, Duration d) {
        Objects.requireNonNull(d, name);
        if (d.isNegative()) {
            throw new IllegalArgumentException(name + " must not be negative: " + d);
        }
    }

    public boolean mortal() {
        return !timeToDie.isZero();
    }

    public static SimulationConfig defaults() {
        return builder().build();
    }
    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        return new Builder()
                .philosophers(philosophers)
                .thinkTime(thinkMin, thinkMax)
                .eatTime(eatMin, eatMax)
                .pickupDelay(pickupDelay)
                .stallTimeout(stallTimeout)
                .timeToDie(timeToDie)
                .threadMode(threadMode)
                .fairLocks(fairLocks)
                .seed(seed);
    }

    public static final class Builder {
        private int philosophers = 5;
        private Duration thinkMin = Duration.ofMillis(300);
        private Duration thinkMax = Duration.ofMillis(900);
        private Duration eatMin = Duration.ofMillis(300);
        private Duration eatMax = Duration.ofMillis(900);
        private Duration pickupDelay = Duration.ZERO;
        private Duration stallTimeout = Duration.ofSeconds(2);
        private Duration timeToDie = Duration.ZERO;
        private ThreadMode threadMode = ThreadMode.PLATFORM;
        private boolean fairLocks = false;
        private long seed = 42L;
        private Builder() {
        }
        public Builder philosophers(int value) {
            this.philosophers = value;
            return this;
        }
        public Builder thinkTime(Duration min, Duration max) {
            this.thinkMin = min;
            this.thinkMax = max;
            return this;
        }
        public Builder thinkTimeMillis(long min, long max) {
            return thinkTime(Duration.ofMillis(min), Duration.ofMillis(max));
        }
        public Builder eatTime(Duration min, Duration max) {
            this.eatMin = min;
            this.eatMax = max;
            return this;
        }
        public Builder eatTimeMillis(long min, long max) {
            return eatTime(Duration.ofMillis(min), Duration.ofMillis(max));
        }
        public Builder pickupDelay(Duration value) {
            this.pickupDelay = value;
            return this;
        }
        public Builder pickupDelayMillis(long value) {
            return pickupDelay(Duration.ofMillis(value));
        }
        public Builder stallTimeout(Duration value) {
            this.stallTimeout = value;
            return this;
        }
        public Builder timeToDie(Duration value) {
            this.timeToDie = value;
            return this;
        }
        public Builder timeToDieMillis(long value) {
            return timeToDie(Duration.ofMillis(value));
        }
        public Builder immortal() {
            return timeToDie(Duration.ZERO);
        }
        public Builder threadMode(ThreadMode value) {
            this.threadMode = value;
            return this;
        }
        public Builder fairLocks(boolean value) {
            this.fairLocks = value;
            return this;
        }
        public Builder seed(long value) {
            this.seed = value;
            return this;
        }
        public SimulationConfig build() {
            return new SimulationConfig(philosophers, thinkMin, thinkMax, eatMin, eatMax,
                    pickupDelay, stallTimeout, timeToDie, threadMode, fairLocks, seed);
        }
    }
}
