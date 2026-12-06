package com.smartatm.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * One line in an account's audit history. A record is an immutable data class:
 * once created, nothing can change it, which is exactly what an audit log needs.
 *
 * @param id           unique transaction id, e.g. TXN-3F9A12BC
 * @param type         what kind of operation it was
 * @param amount       amount in FCFA (0 for non-money events like a PIN change)
 * @param balanceAfter the account balance right after this operation
 * @param timestamp    when it happened
 * @param description  short human-readable text
 */
public record Transaction(String id,
                          TransactionType type,
                          long amount,
                          long balanceAfter,
                          LocalDateTime timestamp,
                          String description) {

    /** Creates a new transaction stamped with the current time and a fresh unique id. */
    public static Transaction create(TransactionType type, long amount,
                                     long balanceAfter, String description) {
        String id = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new Transaction(id, type, amount, balanceAfter, LocalDateTime.now(), description);
    }
}