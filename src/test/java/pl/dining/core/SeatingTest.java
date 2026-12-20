package pl.dining.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeatingTest {
    @Test
    void forksWrapAroundTheTable() {
        assertEquals(0, Seating.leftFork(0));
        assertEquals(1, Seating.rightFork(0, 5));
        assertEquals(4, Seating.leftFork(4));
        assertEquals(0, Seating.rightFork(4, 5), "last philosopher's right fork is fork 0");
    }
    @Test
    void everyForkIsSharedByExactlyTwoNeighbours() {
        int n = 6;
        for (int f = 0; f < n; f++) {
            int[] users = Seating.usersOfFork(f, n);
            assertEquals(f, Seating.rightFork(users[0], n));
            assertEquals(f, Seating.leftFork(users[1]));
            assertTrue(Seating.areNeighbours(users[0], users[1], n));
        }
        assertArrayEquals(new int[]{5, 0}, Seating.usersOfFork(0, n));
    }
    @Test
    void neighbourRelation() {
        assertTrue(Seating.areNeighbours(0, 4, 5));
        assertTrue(Seating.areNeighbours(2, 3, 5));
        assertFalse(Seating.areNeighbours(0, 2, 5));
        assertFalse(Seating.areNeighbours(3, 3, 5));
    }
}
