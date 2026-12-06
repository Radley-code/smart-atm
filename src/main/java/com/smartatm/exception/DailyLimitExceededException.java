package com.smartatm.exception;

/** Thrown when a withdrawal would push the customer over the daily withdrawal ceiling. */
public class DailyLimitExceededException extends Exception {
    public DailyLimitExceededException(String message) {
        super(message);
    }
}