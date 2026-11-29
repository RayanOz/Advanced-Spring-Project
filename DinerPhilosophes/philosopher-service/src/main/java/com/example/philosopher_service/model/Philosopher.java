package com.example.philosopher_service.model;

public class Philosopher {

    private int id;

    private PhilosopherState state;

    private long logicalClock;

    public Philosopher(int id) {
        this.id = id;
        this.state = PhilosopherState.THINKING;
        this.logicalClock = 0;
    }

    public int getId() {
        return id;
    }

    public PhilosopherState getState() {
        return state;
    }

    public void setState(PhilosopherState state) {
        this.state = state;
    }

    public long getLogicalClock() {
        return logicalClock;
    }

    public void incrementLogicalClock() {
        logicalClock++;
    }

}