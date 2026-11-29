package com.example.philosopher_service.model;

import java.time.LocalDateTime;

public class Event {

    private int philosopherId;

    private PhilosopherState state;

    private long logicalClock;

    private LocalDateTime timestamp;

    public Event() {
    }

    public Event(int philosopherId, PhilosopherState state, long logicalClock) {
        this.philosopherId = philosopherId;
        this.state = state;
        this.logicalClock = logicalClock;
        this.timestamp = LocalDateTime.now();
    }

    public int getPhilosopherId() {
        return philosopherId;
    }

    public void setPhilosopherId(int philosopherId) {
        this.philosopherId = philosopherId;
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

    public void setLogicalClock(long logicalClock) {
        this.logicalClock = logicalClock;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

}