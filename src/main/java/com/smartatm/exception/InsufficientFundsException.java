package com.smartatm.exception;

/** Thrown when an account cannot cover an amount (including its minimum balance). */
public class InsufficientFundsException extends Exception {
    public InsufficientFundsException(String message) {
        super(message);
    }
}