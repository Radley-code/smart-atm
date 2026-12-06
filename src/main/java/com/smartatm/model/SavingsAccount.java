package com.smartatm.model;

/** Savings accounts keep a minimum balance and have a lower daily withdrawal limit. */
public class SavingsAccount extends Account {

    private static final long MINIMUM_BALANCE = 5_000;
    private static final long DAILY_LIMIT = 300_000;

    public SavingsAccount(String cardNumber, String ownerName, String pin, long openingBalance) {
        super(cardNumber, ownerName, pin, openingBalance);
    }

    @Override
    public long getMinimumBalance() {
        return MINIMUM_BALANCE;
    }

    @Override
    public long getDailyWithdrawalLimit() {
        return DAILY_LIMIT;
    }

    @Override
    public long calculateWithdrawalFee(long amount) {
        return 0;
    }

    @Override
    public String getAccountType() {
        return "Savings";
    }
}
