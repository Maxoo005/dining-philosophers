package pl.dining.metrics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SafetyMonitorTest {

    @Test
    @DisplayName("non-neighbours may eat together")
    void nonNeighboursAreFine() {
        SafetyMonitor monitor = new SafetyMonitor(5);
        monitor.enterEating(0);
        monitor.enterEating(2);
        assertEquals(0, monitor.violations());
    }

    @Test
    @DisplayName("two neighbours eating at once are reported")
    void neighboursAreDetected() {
        SafetyMonitor monitor = new SafetyMonitor(5);
        monitor.enterEating(1);
        monitor.enterEating(2); // shares fork 2 with philosopher 1
        assertEquals(1, monitor.violations());
    }

    @Test
    @DisplayName("a fork can be reused after it is released")
    void releaseFreesForks() {
        SafetyMonitor monitor = new SafetyMonitor(3);
        monitor.enterEating(0);
        monitor.exitEating(0);
        monitor.enterEating(1);
        monitor.exitEating(1);
        monitor.enterEating(2);
        assertEquals(0, monitor.violations());
    }
}
