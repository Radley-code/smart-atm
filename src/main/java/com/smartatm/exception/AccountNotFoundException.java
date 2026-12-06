package com.smartatm.exception;

/** Thrown when a card number does not match any account. */
public class AccountNotFoundException extends Exception {
    public AccountNotFoundException(String message) {
        super(message);
    }
}