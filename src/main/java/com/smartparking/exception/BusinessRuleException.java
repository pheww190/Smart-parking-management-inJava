package com.smartparking.exception;

/** The request breaks a domain rule (422). */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
