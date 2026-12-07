package com.smartatm;

import com.smartatm.model.Account;
import com.smartatm.repository.CsvAccountRepository;
import com.smartatm.repository.DemoData;
import com.smartatm.service.BankService;
import com.smartatm.service.CashDispenser;

import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws Exception {
        BankService bank = new BankService(CashDispenser.withDefaultStock(),
                new CsvAccountRepository(Path.of("data")));
        bank.loadAccounts(DemoData.seedAccounts());   // saved data if it exists, demo customers otherwise

        Account radley = bank.login("1000200030004001", "1234");
        System.out.println("Balance at start: " + radley.getBalance() + " FCFA");
        bank.withdraw(radley, 10_000);
        System.out.println("Balance after withdrawing 10,000: " + radley.getBalance() + " FCFA");
        System.out.println("Transactions on record: " + radley.getAllTransactions().size());
    }
}
