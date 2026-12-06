package com.smartatm.service;

import com.smartatm.exception.CashUnavailableException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The ATM's cash drawer. Holds a stock of notes and works out which notes to hand out.
 * Planning and dispensing are separate steps so a failed withdrawal never loses cash.
 */
public class CashDispenser {

    /** Notes the machine accepts, biggest first. */
    public static final int[] DENOMINATIONS = {10_000, 5_000, 2_000, 1_000};
    public static final int SMALLEST_NOTE = 1_000;

    private final Map<Integer, Integer> stock = new LinkedHashMap<>();

    /** Creates a drawer with the given stock (note value -> number of notes). */
    public CashDispenser(Map<Integer, Integer> initialStock) {
        for (int note : DENOMINATIONS) {
            stock.put(note, initialStock.getOrDefault(note, 0));
        }
    }

    /** A drawer with a realistic default load: 1,400,000 FCFA in total. */
    public static CashDispenser withDefaultStock() {
        return new CashDispenser(Map.of(10_000, 50, 5_000, 100, 2_000, 100, 1_000, 200));
    }

    /** Total cash in the machine, computed with a Stream. */
    public long getTotalCash() {
        return stock.entrySet().stream()
                .mapToLong(e -> (long) e.getKey() * e.getValue())
                .sum();
    }

    /** A read-only copy of the current stock. */
    public Map<Integer, Integer> getStock() {
        return Map.copyOf(stock);
    }

    /**
     * Works out which notes to pay out. Does NOT change the stock.
     *
     * @return map of note value -> how many notes, biggest notes first
     * @throws CashUnavailableException if the amount cannot be paid exactly
     */
    public Map<Integer, Integer> planDispense(long amount) throws CashUnavailableException {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        if (amount % SMALLEST_NOTE != 0) {
            throw new CashUnavailableException("Amount must be a multiple of 1,000 FCFA.");
        }
        if (amount > getTotalCash()) {
            throw new CashUnavailableException("This ATM does not have enough cash for that amount.");
        }
        Map<Integer, Integer> plan = new LinkedHashMap<>();
        if (!search(0, amount, plan)) {
            throw new CashUnavailableException(
                    "This ATM cannot pay that exact amount with its notes. Try a different amount.");
        }
        return plan;
    }

    /** Removes the planned notes from the drawer. Call only after planDispense succeeded. */
    public void dispense(Map<Integer, Integer> plan) {
        plan.forEach((note, count) -> stock.merge(note, -count, Integer::sum));
    }

    /**
     * Backtracking search: for each note value, try the largest possible count first;
     * if the remainder cannot be paid, step back and try one note fewer.
     */
    private boolean search(int index, long remaining, Map<Integer, Integer> plan) {
        if (remaining == 0) {
            return true;
        }
        if (index == DENOMINATIONS.length) {
            return false;
        }
        int note = DENOMINATIONS[index];
        long maxCount = Math.min(remaining / note, stock.get(note));
        for (long count = maxCount; count >= 0; count--) {
            if (count > 0) {
                plan.put(note, (int) count);
            }
            if (search(index + 1, remaining - count * note, plan)) {
                return true;
            }
            plan.remove(note);
        }
        return false;
    }
}
