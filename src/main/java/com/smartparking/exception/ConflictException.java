package com.smartparking.exception;

/** The request is valid but clashes with current state (409). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
