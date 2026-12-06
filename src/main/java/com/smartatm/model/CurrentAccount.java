package com.smartatm.model;

/** Current: no minimum balance, higher daily limit, flat fee on every withdrawal. */
public class CurrentAccount extends Account {

    private static final long MINIMUM_BALANCE = 0;
    private static final long DAILY_LIMIT = 500_000;
    private static final long WITHDRAWAL_FEE = 100;

    public CurrentAccount(String cardNumber, String ownerName, String pin, long openingBalance) {
        super(cardNumber, ownerName, pin, openingBalance);
    }

    @Override
    public long getMinimumBalance() { return MINIMUM_BALANCE; }

    @Override
    public long getDailyWithdrawalLimit() { return DAILY_LIMIT; }

    @Override
    public long calculateWithdrawalFee(long amount) { return WITHDRAWAL_FEE; }

    @Override
    public String getAccountType() { return "Current"; }
}