package com.smartseat.exception;

import lombok.Getter;

@Getter
public class InsufficientCapacityException extends RuntimeException {
    private final int requiredSeats;
    private final int availableSeats;

    public InsufficientCapacityException(int requiredSeats, int availableSeats, String message) {
        super(message);
        this.requiredSeats = requiredSeats;
        this.availableSeats = availableSeats;
    }
}
