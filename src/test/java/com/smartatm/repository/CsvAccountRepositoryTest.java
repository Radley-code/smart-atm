package com.smartatm.repository;

import com.smartatm.exception.InvalidPinException;
import com.smartatm.model.Account;
import com.smartatm.model.CurrentAccount;
import com.smartatm.model.SavingsAccount;
import com.smartatm.service.BankService;
import com.smartatm.service.CashDispenser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvAccountRepositoryTest {

    private static final String CARD = "1111222233334444";

    @Test
    void savedAccountComesBackIdentical() throws Exception {
        Path dir = Files.createTempDirectory("smartatm-test");
        CsvAccountRepository repo = new CsvAccountRepository(dir);

        Account original = new CurrentAccount(CARD, "Radley", "1234", 100_000);
        original.deposit(5_000);
        original.withdraw(20_000);
        assertThrows(InvalidPinException.class, () -> original.verifyPin("0000"));
        repo.saveAll(List.of(original));

        Account loaded = repo.loadAll().get(0);
        assertEquals("Current", loaded.getAccountType());
        assertEquals(original.getBalance(), loaded.getBalance());
        assertEquals(1, loaded.getFailedAttempts());
        assertEquals(20_000, loaded.getWithdrawnToday());
        assertEquals(2, loaded.getAllTransactions().size());
        assertEquals(original.getAllTransactions().get(1), loaded.getAllTransactions().get(1));
        loaded.verifyPin("1234");   // the saved PIN hash still accepts the real PIN
    }

    @Test
    void lockedCardStaysLockedAfterRestart() throws Exception {
        Path dir = Files.createTempDirectory("smartatm-test");
        BankService first = new BankService(CashDispenser.withDefaultStock(), new CsvAccountRepository(dir));
        first.loadAccounts(List.of(new SavingsAccount(CARD, "Radley", "1234", 50_000)));
        for (int i = 0; i < 3; i++) {
            assertThrows(Exception.class, () -> first.login(CARD, "0000"));
        }

        // "Restart": a brand-new BankService reading the same files
        BankService second = new BankService(CashDispenser.withDefaultStock(), new CsvAccountRepository(dir));
        second.loadAccounts(List.of());
        assertTrue(second.findAccount(CARD).isLocked());
    }

    @Test
    void loadingWithNoFilesGivesEmptyList() throws Exception {
        Path dir = Files.createTempDirectory("smartatm-test");
        assertTrue(new CsvAccountRepository(dir).loadAll().isEmpty());
    }
}
