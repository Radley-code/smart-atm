package com.smartatm.ui;

import com.smartatm.exception.AccountLockedException;
import com.smartatm.exception.AccountNotFoundException;
import com.smartatm.exception.CashUnavailableException;
import com.smartatm.exception.DailyLimitExceededException;
import com.smartatm.exception.InsufficientFundsException;
import com.smartatm.exception.InvalidPinException;
import com.smartatm.model.Account;
import com.smartatm.model.Transaction;
import com.smartatm.repository.CsvAccountRepository;
import com.smartatm.repository.DemoData;
import com.smartatm.service.BankService;
import com.smartatm.service.CashDispenser;

import java.io.PrintStream;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Scanner;
import java.util.stream.Collectors;

/**
 * Text-mode ATM. It uses exactly the same BankService as the graphical version,
 * which proves the business logic is independent of the screen. Handy as a backup demo.
 */
public final class ConsoleApp {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    private final BankService bank;
    private final Scanner in;
    private final PrintStream out;

    ConsoleApp(BankService bank, Scanner in, PrintStream out) {
        this.bank = bank;
        this.in = in;
        this.out = out;
    }

    public static void main(String[] args) {
        BankService bank = new BankService(CashDispenser.withDefaultStock(),
                new CsvAccountRepository(Path.of("data")));
        bank.loadAccounts(DemoData.seedAccounts());
        new ConsoleApp(bank, new Scanner(System.in), System.out).run();
    }

    void run() {
        out.println("==============================");
        out.println("   SMART ATM  (console mode)");
        out.println("==============================");
        Account account = signIn();
        if (account == null) {
            return;
        }
        out.println("\nWelcome, " + account.getOwnerName() + " (" + account.getAccountType() + ")");
        boolean running = true;
        while (running) {
            out.println("\n1) Balance  2) Withdraw  3) Deposit  4) Transfer  5) Mini statement  6) Change PIN  0) Exit");
            switch (ask("Choose")) {
                case "1" -> out.println("Balance: " + account.getBalance() + " FCFA");
                case "2" -> withdraw(account);
                case "3" -> deposit(account);
                case "4" -> transfer(account);
                case "5" -> statement(account);
                case "6" -> changePin(account);
                case "0" -> running = false;
                default -> out.println("Please choose a number from the menu.");
            }
        }
        out.println("Goodbye. Please take your card.");
    }

    private Account signIn() {
        String card = ask("Card number");
        String pin = ask("PIN");
        try {
            return bank.login(card, pin);
        } catch (AccountNotFoundException | InvalidPinException | AccountLockedException e) {
            out.println("Sign-in failed: " + e.getMessage());
            return null;
        }
    }

    private void withdraw(Account account) {
        try {
            Map<Integer, Integer> notes = bank.withdraw(account, readAmount());
            out.println("Dispensed: " + notes.entrySet().stream()
                    .map(e -> e.getValue() + " x " + e.getKey())
                    .collect(Collectors.joining(", ")));
            out.println("New balance: " + account.getBalance() + " FCFA");
        } catch (CashUnavailableException | InsufficientFundsException | DailyLimitExceededException
                 | IllegalArgumentException e) {
            out.println("Declined: " + e.getMessage());
        }
    }

    private void deposit(Account account) {
        try {
            bank.deposit(account, readAmount());
            out.println("New balance: " + account.getBalance() + " FCFA");
        } catch (IllegalArgumentException e) {
            out.println("Declined: " + e.getMessage());
        }
    }

    private void transfer(Account account) {
        String toCard = ask("Recipient card number");
        try {
            bank.transfer(account, toCard, readAmount());
            out.println("Transfer done. New balance: " + account.getBalance() + " FCFA");
        } catch (AccountNotFoundException | InsufficientFundsException | IllegalArgumentException e) {
            out.println("Declined: " + e.getMessage());
        }
    }

    private void statement(Account account) {
        out.println("--- Last 5 transactions ---");
        for (Transaction t : bank.getMiniStatement(account)) {
            out.printf("%s | %-12s | %9d | balance %9d | %s%n",
                    TIME.format(t.timestamp()), t.type(), t.amount(), t.balanceAfter(), t.description());
        }
    }

    private void changePin(Account account) {
        String oldPin = ask("Current PIN");
        String newPin = ask("New PIN (4 digits)");
        try {
            bank.changePin(account, oldPin, newPin);
            out.println("PIN changed.");
        } catch (InvalidPinException | AccountLockedException | IllegalArgumentException e) {
            out.println("Declined: " + e.getMessage());
        }
    }

    private long readAmount() {
        String text = ask("Amount in FCFA");
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please type digits only.");
        }
    }

    private String ask(String prompt) {
        out.print(prompt + ": ");
        return in.hasNextLine() ? in.nextLine().trim() : "0";
    }
}
