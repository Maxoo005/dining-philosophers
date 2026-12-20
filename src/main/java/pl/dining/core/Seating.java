package pl.dining.core;

public final class Seating {
    private Seating() {
    }
    public static int leftFork(int philosopher) {
        return philosopher;
    }
    public static int rightFork(int philosopher, int n) {
        return (philosopher + 1) % n;
    }
    public static int leftNeighbour(int philosopher, int n) {
        return (philosopher - 1 + n) % n;
    }
    public static int rightNeighbour(int philosopher, int n) {
        return (philosopher + 1) % n;
    }
    public static int[] usersOfFork(int fork, int n) {
        return new int[]{(fork - 1 + n) % n, fork};
    }
    public static boolean areNeighbours(int a, int b, int n) {
        return a != b && (rightNeighbour(a, n) == b || leftNeighbour(a, n) == b);
    }
}
