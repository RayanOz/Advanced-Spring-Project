package com.example.supervisor_service.model;

public class ForkPairRequest {

    private int firstForkId;

    private int secondForkId;

    public ForkPairRequest() {
    }

    public int getFirstForkId() {
        return firstForkId;
    }

    public void setFirstForkId(int firstForkId) {
        this.firstForkId = firstForkId;
    }

    public int getSecondForkId() {
        return secondForkId;
    }

    public void setSecondForkId(int secondForkId) {
        this.secondForkId = secondForkId;
    }

}