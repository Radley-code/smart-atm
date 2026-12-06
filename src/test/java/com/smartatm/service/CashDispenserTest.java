package com.smartatm.service;

import com.smartatm.exception.CashUnavailableException;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CashDispenserTest {

    @Test
    void usesLargestNotesFirst() throws Exception {
        CashDispenser d = CashDispenser.withDefaultStock();
        // 37,000 = 3 x 10,000 + 1 x 5,000 + 1 x 2,000
        assertEquals(Map.of(10_000, 3, 5_000, 1, 2_000, 1), d.planDispense(37_000));
    }

    @Test
    void rejectsAmountNotMultipleOfSmallestNote() {
        CashDispenser d = CashDispenser.withDefaultStock();
        assertThrows(CashUnavailableException.class, () -> d.planDispense(1_500));
    }

    @Test
    void backtracksWhereGreedyWouldFail() throws Exception {
        // Greedy would take the 5,000 note, be stuck with 1,000 left, and give up.
        CashDispenser d = new CashDispenser(Map.of(5_000, 1, 2_000, 3));
        assertEquals(Map.of(2_000, 3), d.planDispense(6_000));
    }

    @Test
    void failsWhenMachineLacksCash() {
        CashDispenser d = new CashDispenser(Map.of(1_000, 2));
        assertThrows(CashUnavailableException.class, () -> d.planDispense(5_000));
    }

    @Test
    void dispensingReducesTheStock() throws Exception {
        CashDispenser d = CashDispenser.withDefaultStock();
        long before = d.getTotalCash();
        d.dispense(d.planDispense(12_000));
        assertEquals(before - 12_000, d.getTotalCash());
    }
}
