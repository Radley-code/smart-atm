package com.smartatm.exception;

/** Thrown when a card is locked after too many wrong PIN attempts. */
public class AccountLockedException extends Exception {
    public AccountLockedException(String message) {
        super(message);
    }
}