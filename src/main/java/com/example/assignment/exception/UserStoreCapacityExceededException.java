package com.example.assignment.exception;

public class UserStoreCapacityExceededException extends RuntimeException {

    private final int maxCapacity;

    public UserStoreCapacityExceededException(int maxCapacity) {
        super("User store has reached maximum capacity of " + maxCapacity + " records");
        this.maxCapacity = maxCapacity;
    }

    public int getMaxCapacity() {
        return maxCapacity;
    }
}
