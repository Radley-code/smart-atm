package com.smartatm;

import com.smartatm.model.Account;
import com.smartatm.model.CurrentAccount;
import com.smartatm.model.SavingsAccount;
import com.smartatm.service.BankService;
import com.smartatm.service.CashDispenser;

import java.util.Map;

public class Main {
    public static void main(String[] args) throws Exception {
        BankService bank = new BankService(CashDispenser.withDefaultStock());
        bank.addAccount(new SavingsAccount("1111222233334444", "Radley", "1234", 150_000));
        bank.addAccount(new CurrentAccount("5555666677778888", "Amina", "4321", 400_000));

        Account radley = bank.login("1111222233334444", "1234");
        System.out.println("Logged in: " + radley.getOwnerName() + " (" + radley.getAccountType() + ")");

        Map<Integer, Integer> notes = bank.withdraw(radley, 37_000);
        System.out.println("Notes dispensed: " + notes);

        bank.transfer(radley, "5555666677778888", 20_000);
        System.out.println("Balance now: " + radley.getBalance() + " FCFA");

        System.out.println("--- Mini statement ---");
        bank.getMiniStatement(radley).forEach(t -> System.out.printf("%s | %-12s | %8d | bal %8d | %s%n",
                t.timestamp().toLocalTime().withNano(0), t.type(), t.amount(), t.balanceAfter(), t.description()));
        System.out.println("Cash left in machine: " + bank.getCashInMachine() + " FCFA");
    }
}