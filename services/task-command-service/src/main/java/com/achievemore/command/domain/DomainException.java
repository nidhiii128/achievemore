package com.achievemore.command.domain;

/** Thrown when a command violates a business rule (invalid state transition). */
public class DomainException extends RuntimeException {
    public DomainException(String message) {
        super(message);
    }
}
