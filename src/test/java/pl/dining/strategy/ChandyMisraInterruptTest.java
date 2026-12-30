package pl.dining.strategy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import pl.dining.core.DiningStrategy;
import pl.dining.core.SimulationConfig;
import pl.dining.core.StrategyContext;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;

class ChandyMisraInterruptTest {

    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    @DisplayName("a philosopher that died holding a clean fork does not block its neighbour")
    void deadPhilosopherDoesNotKeepCleanForks() throws InterruptedException {
        DiningStrategy cm = StrategyType.CHANDY_MISRA.create(
                StrategyContext.of(SimulationConfig.builder().philosophers(3).build()));
        cm.acquire(0);
        Thread p2 = Thread.ofPlatform().start(() -> {
            try {
                cm.acquire(2);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        awaitWaiting(p2);
        p2.interrupt();
        p2.join(1_000);
        cm.release(0);
        Thread p1 = Thread.ofPlatform().start(() -> {
            try {
                cm.acquire(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        p1.join(2_000);
        boolean blocked = p1.isAlive();
        p1.interrupt();
        assertFalse(blocked, "P1 is blocked forever by the clean fork of the dead P2");
    }

    private static void awaitWaiting(Thread t) throws InterruptedException {
        long deadline = System.nanoTime() + 2_000_000_000L;
        while (t.getState() != Thread.State.WAITING && System.nanoTime() < deadline) {
            Thread.sleep(1);
        }
    }
}
