
package com.example.monitor_service.model;

import java.time.LocalDateTime;

public class Event {

    private int philosopherId;
    private String state;
    private long logicalClock;
    private LocalDateTime timestamp;

    public Event() {
    }

    public Event(
            int philosopherId,
            String state,
            long logicalClock) {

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

    public String getState() {
        return state;
    }

    public void setState(String state) {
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
