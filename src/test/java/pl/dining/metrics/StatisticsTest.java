package pl.dining.metrics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StatisticsTest {

    private static final double EPS = 1e-9;

    @Test
    @DisplayName("Jain index: 1 for equal shares, 1/n when one gets everything")
    void jainIndex() {
        assertEquals(1.0, Statistics.jainFairnessIndex(new long[]{7, 7, 7, 7}), EPS);
        assertEquals(0.25, Statistics.jainFairnessIndex(new long[]{10, 0, 0, 0}), EPS);
        // (1+2+3)^2 / (3 * (1+4+9)) = 36 / 42
        assertEquals(36.0 / 42.0, Statistics.jainFairnessIndex(new long[]{1, 2, 3}), EPS);
        assertEquals(1.0, Statistics.jainFairnessIndex(new long[]{0, 0}), EPS);
    }

    @Test
    @DisplayName("nearest-rank percentile")
    void percentile() {
        long[] sorted = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10};
        assertEquals(5, Statistics.percentileOfSorted(sorted, 50));
        assertEquals(10, Statistics.percentileOfSorted(sorted, 95));
        assertEquals(10, Statistics.percentileOfSorted(sorted, 100));
        assertEquals(1, Statistics.percentileOfSorted(sorted, 1));
        assertEquals(0, Statistics.percentileOfSorted(new long[0], 50));
        assertThrows(IllegalArgumentException.class, () -> Statistics.percentileOfSorted(sorted, 0));
    }

    @Test
    @DisplayName("mean, sample standard deviation and coefficient of variation")
    void meanAndDeviation() {
        long[] v = {2, 4, 4, 4, 5, 5, 7, 9};
        assertEquals(5.0, Statistics.mean(v), EPS);
        assertEquals(Math.sqrt(32.0 / 7.0), Statistics.stdDev(v), EPS);
        assertEquals(Math.sqrt(32.0 / 7.0) / 5.0, Statistics.coefficientOfVariation(v), EPS);
        assertEquals(0.0, Statistics.stdDev(new double[]{3.0}), EPS);
    }
}
