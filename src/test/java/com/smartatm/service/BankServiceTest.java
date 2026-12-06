package com.smartatm.service;

import com.smartatm.exception.AccountNotFoundException;
import com.smartatm.exception.InsufficientFundsException;
import com.smartatm.model.Account;
import com.smartatm.model.CurrentAccount;
import com.smartatm.model.SavingsAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BankServiceTest {

    private static final String CARD_A = "1111222233334444";
    private static final String CARD_B = "5555666677778888";

    private BankService bank;

    @BeforeEach
    void setUp() {
        bank = new BankService(CashDispenser.withDefaultStock());
    }

    @Test
    void loginSucceedsWithCorrectCredentials() throws Exception {
        bank.addAccount(new SavingsAccount(CARD_A, "Radley", "1234", 50_000));
        Account acc = bank.login(CARD_A, "1234");
        assertEquals("Radley", acc.getOwnerName());
    }

    @Test
    void loginFailsForUnknownCard() {
        assertThrows(AccountNotFoundException.class, () -> bank.login(CARD_A, "1234"));
    }

    @Test
    void withdrawReturnsNotesAndDebitsAccount() throws Exception {
        Account acc = new CurrentAccount(CARD_A, "Radley", "1234", 100_000);
        bank.addAccount(acc);
        Map<Integer, Integer> notes = bank.withdraw(acc, 20_000);
        assertEquals(Map.of(10_000, 2), notes);
        assertEquals(79_900, acc.getBalance());   // 100,000 - 20,000 - 100 fee
    }

    @Test
    void failedWithdrawalDoesNotConsumeCash() {
        Account acc = new SavingsAccount(CARD_A, "Radley", "1234", 10_000);
        bank.addAccount(acc);
        long cashBefore = bank.getCashInMachine();
        assertThrows(InsufficientFundsException.class, () -> bank.withdraw(acc, 6_000));
        assertEquals(cashBefore, bank.getCashInMachine());
        assertEquals(10_000, acc.getBalance());
    }

    @Test
    void transferMovesMoneyBetweenAccounts() throws Exception {
        Account a = new CurrentAccount(CARD_A, "Radley", "1234", 50_000);
        Account b = new SavingsAccount(CARD_B, "Amina", "4321", 10_000);
        bank.addAccount(a);
        bank.addAccount(b);
        bank.transfer(a, CARD_B, 20_000);
        assertEquals(30_000, a.getBalance());
        assertEquals(30_000, b.getBalance());
    }

    @Test
    void transferToOwnAccountIsRejected() {
        Account a = new CurrentAccount(CARD_A, "Radley", "1234", 50_000);
        bank.addAccount(a);
        assertThrows(IllegalArgumentException.class, () -> bank.transfer(a, CARD_A, 1_000));
    }

    @Test
    void transferToUnknownAccountLeavesSenderUntouched() {
        Account a = new CurrentAccount(CARD_A, "Radley", "1234", 50_000);
        bank.addAccount(a);
        assertThrows(AccountNotFoundException.class, () -> bank.transfer(a, CARD_B, 1_000));
        assertEquals(50_000, a.getBalance());
    }

    @Test
    void transferRespectsSendersMinimumBalance() {
        Account a = new SavingsAccount(CARD_A, "Radley", "1234", 10_000);
        Account b = new CurrentAccount(CARD_B, "Amina", "4321", 0);
        bank.addAccount(a);
        bank.addAccount(b);
        assertThrows(InsufficientFundsException.class, () -> bank.transfer(a, CARD_B, 6_000));
        assertEquals(10_000, a.getBalance());
        assertEquals(0, b.getBalance());
    }
}