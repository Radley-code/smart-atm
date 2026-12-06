package com.smartatm.exception;

/** Thrown when the ATM cannot pay out the requested amount in its available notes. */
public class CashUnavailableException extends Exception {
    public CashUnavailableException(String message) {
        super(message);
    }
}