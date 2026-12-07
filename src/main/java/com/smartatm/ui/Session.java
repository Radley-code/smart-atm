package com.smartatm.ui;

import com.smartatm.model.Account;
import com.smartatm.service.BankService;

/** Everything a screen needs to serve the customer who is currently logged in. */
record Session(BankService bank, Account account, Toast toast, Runnable logout) { }
