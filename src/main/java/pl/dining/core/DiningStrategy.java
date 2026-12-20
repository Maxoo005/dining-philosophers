package pl.dining.core;

public interface DiningStrategy {

    void acquire(int philosopher) throws InterruptedException;

    void release(int philosopher);
}