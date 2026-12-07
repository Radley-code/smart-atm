package com.smartatm.repository;

import com.smartatm.model.Account;

import java.io.IOException;
import java.util.Collection;
import java.util.List;

/** Anything that can store and retrieve accounts (CSV today, a database tomorrow). */
public interface AccountRepository {

    /** Loads every saved account, or an empty list if nothing has been saved yet. */
    List<Account> loadAll() throws IOException;

    /** Saves all accounts and their transaction history, replacing what was stored. */
    void saveAll(Collection<Account> accounts) throws IOException;
}
