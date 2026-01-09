package com.example.houseofada.exception;

public class UnauthorizedOrderActionException extends RuntimeException {
    public UnauthorizedOrderActionException(String message) {
        super(message);
    }
}
