package com.smartatm.repository;

import com.smartatm.model.Account;
import com.smartatm.model.CurrentAccount;
import com.smartatm.model.SavingsAccount;

import java.util.List;

/** The customers created the very first time the ATM runs (no saved data yet). */
public final class DemoData {

    private DemoData() { }

    public static List<Account> seedAccounts() {
        return List.of(
                new SavingsAccount("1000200030004001", "Radley", "1234", 250_000),
                new CurrentAccount("1000200030004002", "Rejoice", "4321", 480_000),
                new SavingsAccount("1000200030004003", "Gilet", "1111", 90_000),
                new CurrentAccount("1000200030004004", "Gabriel", "2222", 1_200_000));
    }
}
