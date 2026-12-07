package com.smartatm.service;

import com.smartatm.exception.AccountLockedException;
import com.smartatm.exception.AccountNotFoundException;
import com.smartatm.exception.CashUnavailableException;
import com.smartatm.exception.DailyLimitExceededException;
import com.smartatm.exception.InsufficientFundsException;
import com.smartatm.exception.InvalidPinException;
import com.smartatm.model.Account;
import com.smartatm.model.Transaction;
import com.smartatm.repository.AccountRepository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The bank's brain. The screens talk only to this class; it coordinates
 * accounts, the cash drawer and storage so every operation is all-or-nothing.
 */
public class BankService {

    private final Map<String, Account> accounts = new HashMap<>();   // card number -> account
    private final CashDispenser dispenser;
    private final AccountRepository repository;                      // null = no saving (unit tests)

    public BankService(CashDispenser dispenser) {
        this(dispenser, null);
    }

    public BankService(CashDispenser dispenser, AccountRepository repository) {
        this.dispenser = dispenser;
        this.repository = repository;
    }

    /** Loads saved accounts; if nothing is saved yet, starts from the fallback list and saves it. */
    public void loadAccounts(List<Account> fallback) {
        try {
            List<Account> loaded = repository == null ? List.of() : repository.loadAll();
            (loaded.isEmpty() ? fallback : loaded).forEach(this::addAccount);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load accounts", e);
        }
        persist();
    }

    public void addAccount(Account account) {
        if (accounts.containsKey(account.getCardNumber())) {
            throw new IllegalArgumentException("Card number already exists.");
        }
        accounts.put(account.getCardNumber(), account);
    }

    public Account findAccount(String cardNumber) throws AccountNotFoundException {
        return Optional.ofNullable(accounts.get(cardNumber))
                .orElseThrow(() -> new AccountNotFoundException("Card not recognised."));
    }

    /** Checks card + PIN and returns the account for the session. */
    public Account login(String cardNumber, String pin)
            throws AccountNotFoundException, InvalidPinException, AccountLockedException {
        Account account = findAccount(cardNumber);
        try {
            account.verifyPin(pin);
        } finally {
            persist();   // failed attempts and the lock must survive a restart
        }
        return account;
    }

    /**
     * Withdraws cash. Order matters: plan the notes, debit the account, then take the
     * notes out of the drawer. If any step fails, nothing has been changed yet.
     *
     * @return the notes dispensed (note value -> count)
     */
    public Map<Integer, Integer> withdraw(Account account, long amount)
            throws CashUnavailableException, InsufficientFundsException, DailyLimitExceededException {
        Map<Integer, Integer> plan = dispenser.planDispense(amount);   // 1. can the machine pay it?
        account.withdraw(amount);                                      // 2. may the account pay it?
        dispenser.dispense(plan);                                      // 3. hand over the notes
        persist();
        return plan;
    }

    public void deposit(Account account, long amount) {
        account.deposit(amount);
        persist();
    }

    /** Moves money between two accounts: both sides succeed or neither changes. */
    public void transfer(Account from, String toCard, long amount)
            throws AccountNotFoundException, InsufficientFundsException {
        if (from.getCardNumber().equals(toCard)) {
            throw new IllegalArgumentException("You cannot transfer to your own account.");
        }
        Account to = findAccount(toCard);              // fails first if the target does not exist
        from.transferOut(amount, toCard);              // fails before any money moves
        to.transferIn(amount, from.getCardNumber());   // cannot fail after the line above
        persist();
    }

    public void changePin(Account account, String oldPin, String newPin)
            throws InvalidPinException, AccountLockedException {
        try {
            account.changePin(oldPin, newPin);
        } finally {
            persist();
        }
    }

    /** The last 5 transactions, oldest first. */
    public List<Transaction> getMiniStatement(Account account) {
        return account.getLastTransactions(5);
    }

    public long getCashInMachine() {
        return dispenser.getTotalCash();
    }

    private void persist() {
        if (repository == null) {
            return;
        }
        try {
            repository.saveAll(accounts.values());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save data", e);
        }
    }
}
