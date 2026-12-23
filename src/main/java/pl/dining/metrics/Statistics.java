package pl.dining.metrics;

import java.util.Arrays;

/**
 * Small, dependency-free statistics toolbox used by metrics and benchmark aggregation.
 */
public final class Statistics {

    private Statistics() {
    }

    public static double mean(long[] values) {
        if (values.length == 0) {
            return 0.0;
        }
        double sum = 0;
        for (long v : values) {
            sum += v;
        }
        return sum / values.length;
    }

    public static double mean(double[] values) {
        if (values.length == 0) {
            return 0.0;
        }
        double sum = 0;
        for (double v : values) {
            sum += v;
        }
        return sum / values.length;
    }

    /** Sample standard deviation (divides by n - 1); 0 for fewer than two values. */
    public static double stdDev(double[] values) {
        if (values.length < 2) {
            return 0.0;
        }
        double m = mean(values);
        double sq = 0;
        for (double v : values) {
            sq += (v - m) * (v - m);
        }
        return Math.sqrt(sq / (values.length - 1));
    }

    public static double stdDev(long[] values) {
        return stdDev(Arrays.stream(values).asDoubleStream().toArray());
    }

    /** Coefficient of variation = stdDev / mean. 0 means perfectly even distribution. */
    public static double coefficientOfVariation(long[] values) {
        double m = mean(values);
        return m == 0 ? 0.0 : stdDev(values) / m;
    }

    /**
     * Jain's fairness index (Jain, Chiu, Hawe 1984):
     * <pre>  J = (sum x_i)^2 / (n * sum x_i^2)  </pre>
     * J = 1 when every philosopher ate the same number of times, J = 1/n when one philosopher
     * got everything. By convention returns 1 when nobody ate at all (nothing to be unfair about).
     */
    public static double jainFairnessIndex(long[] values) {
        if (values.length == 0) {
            return 1.0;
        }
        double sum = 0;
        double sumSq = 0;
        for (long v : values) {
            sum += v;
            sumSq += (double) v * v;
        }
        return sumSq == 0 ? 1.0 : (sum * sum) / (values.length * sumSq);
    }

    /**
     * Percentile using the nearest-rank method on a <b>sorted</b> array.
     *
     * @param sorted     ascending values
     * @param percentile in (0, 100]
     */
    public static long percentileOfSorted(long[] sorted, double percentile) {
        if (percentile <= 0 || percentile > 100) {
            throw new IllegalArgumentException("percentile must be in (0, 100]: " + percentile);
        }
        if (sorted.length == 0) {
            return 0;
        }
        int rank = (int) Math.ceil(percentile / 100.0 * sorted.length);
        return sorted[Math.max(0, rank - 1)];
    }

    public static long min(long[] values) {
        return values.length == 0 ? 0 : Arrays.stream(values).min().getAsLong();
    }

    public static long max(long[] values) {
        return values.length == 0 ? 0 : Arrays.stream(values).max().getAsLong();
    }
}
