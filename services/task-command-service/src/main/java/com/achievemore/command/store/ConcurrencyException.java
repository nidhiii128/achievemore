package com.achievemore.command.store;

/** Thrown when an append loses the optimistic-concurrency race. */
public class ConcurrencyException extends RuntimeException {
    public ConcurrencyException(String message) {
        super(message);
    }
}
