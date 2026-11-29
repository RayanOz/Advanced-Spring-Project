package com.example.supervisor_service.model;

public class Fork {

    private int id;

    private boolean available;

    public Fork(int id) {
        this.id = id;
        this.available = true;
    }

    public int getId() {
        return id;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

}