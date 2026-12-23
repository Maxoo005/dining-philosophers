package pl.dining.metrics;

import java.util.Arrays;

/**
 * Growable array of primitive longs (no boxing, no {@code List<Long>} overhead).
 * <p>
 * <b>Not thread-safe by design:</b> every philosopher owns its own instance and is its only writer.
 * Other threads read it only after the writer thread has terminated; {@link Thread#join()}
 * establishes the happens-before edge that makes the data visible.
 */
public final class LongSamples {

    private long[] data;
    private int size;

    public LongSamples() {
        this(256);
    }

    public LongSamples(int initialCapacity) {
        this.data = new long[Math.max(1, initialCapacity)];
    }

    public void add(long value) {
        if (size == data.length) {
            data = Arrays.copyOf(data, data.length * 2);
        }
        data[size++] = value;
    }

    public int size() {
        return size;
    }

    public long[] toArray() {
        return Arrays.copyOf(data, size);
    }

    /** Concatenates several sample sets into one array. */
    public static long[] concat(LongSamples[] parts) {
        int total = 0;
        for (LongSamples p : parts) {
            total += p.size;
        }
        long[] out = new long[total];
        int pos = 0;
        for (LongSamples p : parts) {
            System.arraycopy(p.data, 0, out, pos, p.size);
            pos += p.size;
        }
        return out;
    }
}
