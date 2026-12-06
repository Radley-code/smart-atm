package com.smartatm.exception;

/** Thrown when the PIN is wrong. Tells the caller how many attempts remain. */
public class InvalidPinException extends Exception {
    private final int remainingAttempts;

    public InvalidPinException(String message, int remainingAttempts) {
        super(message);
        this.remainingAttempts = remainingAttempts;
    }

    public int getRemainingAttempts() {
        return remainingAttempts;
    }
}