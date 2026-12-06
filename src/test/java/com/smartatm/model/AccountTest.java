package com.smartatm.model;

import com.smartatm.exception.AccountLockedException;
import com.smartatm.exception.DailyLimitExceededException;
import com.smartatm.exception.InsufficientFundsException;
import com.smartatm.exception.InvalidPinException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccountTest {

    private static final String CARD = "1234567890123456";
    private static final String PIN = "1234";

    @Test
    void depositIncreasesBalance() {
        Account acc = new SavingsAccount(CARD, "Radley", PIN, 10_000);
        acc.deposit(5_000);
        assertEquals(15_000, acc.getBalance());
    }

    @Test
    void depositRejectsZeroOrNegativeAmount() {
        Account acc = new SavingsAccount(CARD, "Radley", PIN, 10_000);
        assertThrows(IllegalArgumentException.class, () -> acc.deposit(0));
        assertThrows(IllegalArgumentException.class, () -> acc.deposit(-500));
    }

    @Test
    void savingsMustKeepMinimumBalance() throws Exception {
        Account acc = new SavingsAccount(CARD, "Radley", PIN, 10_000);
        // 10,000 - 6,000 = 4,000, below the 5,000 minimum
        assertThrows(InsufficientFundsException.class, () -> acc.withdraw(6_000));
        // 10,000 - 5,000 = 5,000, exactly the minimum: allowed
        acc.withdraw(5_000);
        assertEquals(5_000, acc.getBalance());
    }

    @Test
    void currentAccountChargesFlatFee() throws Exception {
        Account acc = new CurrentAccount(CARD, "Radley", PIN, 100_000);
        acc.withdraw(20_000);
        // 100,000 - 20,000 - 100 fee
        assertEquals(79_900, acc.getBalance());
    }

    @Test
    void dailyLimitIsEnforced() throws Exception {
        Account acc = new SavingsAccount(CARD, "Radley", PIN, 2_000_000);
        acc.withdraw(300_000); // reaches the 300,000 Savings limit
        assertThrows(DailyLimitExceededException.class, () -> acc.withdraw(1_000));
    }

    @Test
    void threeWrongPinsLockTheCard() throws Exception {
        Account acc = new SavingsAccount(CARD, "Radley", PIN, 10_000);

        InvalidPinException first = assertThrows(InvalidPinException.class, () -> acc.verifyPin("0000"));
        assertEquals(2, first.getRemainingAttempts());

        InvalidPinException second = assertThrows(InvalidPinException.class, () -> acc.verifyPin("0000"));
        assertEquals(1, second.getRemainingAttempts());

        assertThrows(AccountLockedException.class, () -> acc.verifyPin("0000"));
        assertTrue(acc.isLocked());

        // Even the correct PIN no longer works once locked
        assertThrows(AccountLockedException.class, () -> acc.verifyPin(PIN));
    }

    @Test
    void correctPinResetsFailureCounter() throws Exception {
        Account acc = new SavingsAccount(CARD, "Radley", PIN, 10_000);
        assertThrows(InvalidPinException.class, () -> acc.verifyPin("9999"));
        acc.verifyPin(PIN);
        assertEquals(0, acc.getFailedAttempts());
        assertFalse(acc.isLocked());
    }

    @Test
    void changePinWorksAndOldPinStopsWorking() throws Exception {
        Account acc = new SavingsAccount(CARD, "Radley", PIN, 10_000);
        acc.changePin(PIN, "4321");
        acc.verifyPin("4321");
        assertThrows(InvalidPinException.class, () -> acc.verifyPin(PIN));
    }

    @Test
    void miniStatementReturnsOnlyLastFive() {
        Account acc = new SavingsAccount(CARD, "Radley", PIN, 10_000);
        for (int i = 1; i <= 7; i++) {
            acc.deposit(i * 1_000L);
        }
        var last5 = acc.getLastTransactions(5);
        assertEquals(5, last5.size());
        assertEquals(3_000, last5.get(0).amount());  // oldest of the five (deposit #3)
        assertEquals(7_000, last5.get(4).amount());  // newest (deposit #7)
    }

    @Test
    void invalidCardOrPinFormatIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SavingsAccount("123", "X", PIN, 0));
        assertThrows(IllegalArgumentException.class, () -> new SavingsAccount(CARD, "X", "12", 0));
    }
}