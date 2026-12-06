package com.smartatm.service;

import com.smartatm.exception.AccountLockedException;
import com.smartatm.exception.AccountNotFoundException;
import com.smartatm.exception.CashUnavailableException;
import com.smartatm.exception.DailyLimitExceededException;
import com.smartatm.exception.InsufficientFundsException;
import com.smartatm.exception.InvalidPinException;
import com.smartatm.model.Account;
import com.smartatm.model.Transaction;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Coordinates ATM actions across customer accounts and the cash dispenser. */
public class BankService {

    private final Map<String, Account> accounts = new HashMap<>();
    private final CashDispenser cashDispenser;

    public BankService(CashDispenser cashDispenser) {
        if (cashDispenser == null) {
            throw new IllegalArgumentException("Cash dispenser is required.");
        }
        this.cashDispenser = cashDispenser;
    }

    /** Registers an account by its card number. */
    public void addAccount(Account account) {
        if (account == null) {
            throw new IllegalArgumentException("Account is required.");
        }
        accounts.put(account.getCardNumber(), account);
    }

    /** Finds an account and verifies the supplied PIN. */
    public Account login(String cardNumber, String pin)
            throws AccountNotFoundException, InvalidPinException, AccountLockedException {
        Account account = accounts.get(cardNumber);
        if (account == null) {
            throw new AccountNotFoundException("No account found for that card number.");
        }
        account.verifyPin(pin);
        return account;
    }

    /** Plans notes, checks the account, then updates the account and cash drawer. */
    public Map<Integer, Integer> withdraw(Account account, long amount)
            throws InsufficientFundsException, DailyLimitExceededException, CashUnavailableException {
        requireRegisteredAccount(account);
        Map<Integer, Integer> notes = cashDispenser.planDispense(amount);
        account.withdraw(amount);
        cashDispenser.dispense(notes);
        return notes;
    }

    /** Transfers money between two registered accounts. */
    public void transfer(Account sender, String recipientCard, long amount)
            throws AccountNotFoundException, InsufficientFundsException {
        requireRegisteredAccount(sender);
        Account recipient = accounts.get(recipientCard);
        if (recipient == null) {
            throw new AccountNotFoundException("Recipient account was not found.");
        }
        if (sender == recipient) {
            throw new IllegalArgumentException("You cannot transfer money to the same account.");
        }

        // Resolve all validations before changing either balance.
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        if (sender.getBalance() - amount < sender.getMinimumBalance()) {
            throw new InsufficientFundsException("Insufficient funds for this transfer.");
        }
        sender.transferOut(amount, recipientCard);
        recipient.transferIn(amount, sender.getCardNumber());
    }

    /** Returns the most recent five transactions for an account. */
    public List<Transaction> getMiniStatement(Account account) {
        requireRegisteredAccount(account);
        return account.getLastTransactions(5);
    }

    public long getCashInMachine() {
        return cashDispenser.getTotalCash();
    }

    private void requireRegisteredAccount(Account account) {
        if (account == null || accounts.get(account.getCardNumber()) != account) {
            throw new IllegalArgumentException("Account is not registered with this ATM.");
        }
    }
}
