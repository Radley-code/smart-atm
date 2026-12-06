package com.smartatm.model;

/** The kinds of operations that appear in an account's history. */
public enum TransactionType {
    DEPOSIT,
    WITHDRAWAL,
    TRANSFER_OUT,
    TRANSFER_IN,
    PIN_CHANGE
}