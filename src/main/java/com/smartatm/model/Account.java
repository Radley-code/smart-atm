package com.smartatm.model;

import com.smartatm.exception.AccountLockedException;
import com.smartatm.exception.DailyLimitExceededException;
import com.smartatm.exception.InsufficientFundsException;
import com.smartatm.exception.InvalidPinException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;

/**
 * Template for every bank account. It holds everything accounts have in common
 * (card, PIN, balance, history) and defines the withdrawal algorithm once.
 * Subclasses only supply the rules that differ: minimum balance, daily limit, fee.
 */
public abstract class Account {

    public static final int MAX_PIN_ATTEMPTS = 3;

    private final String cardNumber;
    private final String ownerName;
    private String pinHash;            // never the PIN itself
    private long balance;               // FCFA has no cents, so a whole number (long) is exact
    private boolean locked;
    private int failedAttempts;
    private long withdrawnToday;
    private LocalDate lastWithdrawalDate;
    private final List<Transaction> transactions = new ArrayList<>();

    protected Account(String cardNumber, String ownerName, String pin, long openingBalance) {
        if (cardNumber == null || !cardNumber.matches("\\d{16}")) {
            throw new IllegalArgumentException("Card number must be exactly 16 digits.");
        }
        requireValidPinFormat(pin);
        if (openingBalance < 0) {
            throw new IllegalArgumentException("Opening balance cannot be negative.");
        }
        this.cardNumber = cardNumber;
        this.ownerName = ownerName;
        this.pinHash = hashPin(cardNumber, pin);
        this.balance = openingBalance;
    }

    // ---------- Rules that each account type MUST define (polymorphism) ----------

    /** The lowest balance the account may ever hold after a withdrawal. */
    public abstract long getMinimumBalance();

    /** The most the customer may withdraw in one day. */
    public abstract long getDailyWithdrawalLimit();

    /** The fee charged for withdrawing the given amount. */
    public abstract long calculateWithdrawalFee(long amount);

    /** Display name of the account type, e.g. "Savings". */
    public abstract String getAccountType();

    // ---------- PIN handling ----------

    /**
     * Checks a PIN attempt. A correct PIN resets the failure counter.
     * A wrong PIN counts as a failure; the third consecutive failure locks the card.
     */
    public void verifyPin(String attempt) throws InvalidPinException, AccountLockedException {
        if (locked) {
            throw new AccountLockedException("This card is locked. Please contact your bank.");
        }
        if (pinHash.equals(hashPin(cardNumber, attempt))) {
            failedAttempts = 0;
            return;
        }
        failedAttempts++;
        if (failedAttempts >= MAX_PIN_ATTEMPTS) {
            locked = true;
            throw new AccountLockedException("Too many wrong PINs. Your card has been locked.");
        }
        int remaining = MAX_PIN_ATTEMPTS - failedAttempts;
        throw new InvalidPinException("Wrong PIN. " + remaining + " attempt(s) left.", remaining);
    }

    /** Changes the PIN after re-checking the old one. */
    public void changePin(String oldPin, String newPin)
            throws InvalidPinException, AccountLockedException {
        verifyPin(oldPin);
        requireValidPinFormat(newPin);
        this.pinHash = hashPin(cardNumber, newPin);
        record(TransactionType.PIN_CHANGE, 0, "PIN changed");
    }

    // ---------- Money operations ----------

    public void deposit(long amount) {
        requirePositive(amount);
        balance += amount;
        record(TransactionType.DEPOSIT, amount, "Cash deposit");
    }

    /**
     * Withdraws money. The steps are the same for every account type;
     * only the numbers (limit, minimum, fee) come from the subclass.
     */
    public void withdraw(long amount) throws InsufficientFundsException, DailyLimitExceededException {
        requirePositive(amount);
        resetDailyCounterIfNewDay();

        long remainingToday = getDailyWithdrawalLimit() - withdrawnToday;
        if (amount > remainingToday) {
            throw new DailyLimitExceededException("Daily limit of " + getDailyWithdrawalLimit()
                    + " FCFA exceeded. You can still withdraw " + remainingToday + " FCFA today.");
        }

        long fee = calculateWithdrawalFee(amount);
        long totalDebit = amount + fee;
        if (balance - totalDebit < getMinimumBalance()) {
            throw new InsufficientFundsException("Insufficient funds. You must keep at least "
                    + getMinimumBalance() + " FCFA (fee: " + fee + " FCFA).");
        }

        balance -= totalDebit;
        withdrawnToday += amount;
        lastWithdrawalDate = LocalDate.now();
        record(TransactionType.WITHDRAWAL, amount,
                fee > 0 ? "Cash withdrawal (fee " + fee + " FCFA)" : "Cash withdrawal");
    }

    // ---------- Transfers (called by BankService, always as a pair) ----------

    /** Takes money out of this account as the sending side of a transfer. */
    public void transferOut(long amount, String toCard) throws InsufficientFundsException {
        requirePositive(amount);
        if (balance - amount < getMinimumBalance()) {
            throw new InsufficientFundsException("Insufficient funds. You must keep at least "
                    + getMinimumBalance() + " FCFA in this account.");
        }
        balance -= amount;
        record(TransactionType.TRANSFER_OUT, amount, "Transfer to " + maskCardNumber(toCard));
    }

    /** Adds money to this account as the receiving side of a transfer. */
    public void transferIn(long amount, String fromCard) {
        requirePositive(amount);
        balance += amount;
        record(TransactionType.TRANSFER_IN, amount, "Transfer from " + maskCardNumber(fromCard));
    }

    /** Hides all but the last 4 digits, e.g. "************4444". */
    public static String maskCardNumber(String cardNumber) {
        return "*".repeat(Math.max(0, cardNumber.length() - 4))
                + cardNumber.substring(Math.max(0, cardNumber.length() - 4));
    }

    // ---------- History ----------

    /** The last n transactions, oldest first. Uses a Stream: skip everything except the final n. */
    public List<Transaction> getLastTransactions(int n) {
        return transactions.stream()
                .skip(Math.max(0, transactions.size() - n))
                .toList();
    }

    public List<Transaction> getAllTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    // ---------- Getters ----------

    public String getCardNumber() { return cardNumber; }
    public String getOwnerName() { return ownerName; }
    public long getBalance() { return balance; }
    public boolean isLocked() { return locked; }
    public int getFailedAttempts() { return failedAttempts; }
    public long getWithdrawnToday() { return withdrawnToday; }
    public LocalDate getLastWithdrawalDate() { return lastWithdrawalDate; }
    public String getPinHash() { return pinHash; }

    // ---------- Used only by the repository when loading from storage ----------

    /** Puts a freshly built account back into the exact state it had when it was saved. */
    public void restoreState(String pinHash, long balance, boolean locked, int failedAttempts,
                             long withdrawnToday, LocalDate lastWithdrawalDate,
                             List<Transaction> history) {
        this.pinHash = pinHash;
        this.balance = balance;
        this.locked = locked;
        this.failedAttempts = failedAttempts;
        this.withdrawnToday = withdrawnToday;
        this.lastWithdrawalDate = lastWithdrawalDate;
        this.transactions.clear();
        this.transactions.addAll(history);
    }

    /** SHA-256 of "cardNumber:pin". The card number acts as a salt. */
    private static String hashPin(String cardNumber, String pin) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((cardNumber + ":" + pin).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    // ---------- Internal helpers ----------

    /** Adds a line to the history using the current balance. */
    protected void record(TransactionType type, long amount, String description) {
        transactions.add(Transaction.create(type, amount, balance, description));
    }

    private void resetDailyCounterIfNewDay() {
        if (lastWithdrawalDate != null && !lastWithdrawalDate.equals(LocalDate.now())) {
            withdrawnToday = 0;
        }
    }

    private static void requirePositive(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
    }

    private static void requireValidPinFormat(String pin) {
        if (pin == null || !pin.matches("\\d{4}")) {
            throw new IllegalArgumentException("PIN must be exactly 4 digits.");
        }
    }
}
