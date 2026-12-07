package com.smartatm.repository;

import com.smartatm.model.Account;
import com.smartatm.model.CurrentAccount;
import com.smartatm.model.SavingsAccount;
import com.smartatm.model.Transaction;
import com.smartatm.model.TransactionType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Stores accounts in data/accounts.csv and their history in data/transactions.csv. */
public class CsvAccountRepository implements AccountRepository {

    private static final String ACCOUNT_HEADER =
            "type,cardNumber,owner,pinHash,balance,locked,failedAttempts,withdrawnToday,lastWithdrawalDate";
    private static final String TRANSACTION_HEADER =
            "cardNumber,id,type,amount,balanceAfter,timestamp,description";

    private final Path accountsFile;
    private final Path transactionsFile;

    public CsvAccountRepository(Path dataDirectory) {
        this.accountsFile = dataDirectory.resolve("accounts.csv");
        this.transactionsFile = dataDirectory.resolve("transactions.csv");
    }

    @Override
    public void saveAll(Collection<Account> accounts) throws IOException {
        Files.createDirectories(accountsFile.toAbsolutePath().getParent());
        List<String> accountLines = new ArrayList<>();
        List<String> transactionLines = new ArrayList<>();
        accountLines.add(ACCOUNT_HEADER);
        transactionLines.add(TRANSACTION_HEADER);

        for (Account a : accounts) {
            accountLines.add(String.join(",",
                    a.getAccountType(), a.getCardNumber(), clean(a.getOwnerName()), a.getPinHash(),
                    String.valueOf(a.getBalance()), String.valueOf(a.isLocked()),
                    String.valueOf(a.getFailedAttempts()), String.valueOf(a.getWithdrawnToday()),
                    a.getLastWithdrawalDate() == null ? "" : a.getLastWithdrawalDate().toString()));
            for (Transaction t : a.getAllTransactions()) {
                transactionLines.add(String.join(",",
                        a.getCardNumber(), t.id(), t.type().name(), String.valueOf(t.amount()),
                        String.valueOf(t.balanceAfter()), t.timestamp().toString(), clean(t.description())));
            }
        }
        writeAtomically(accountsFile, accountLines);
        writeAtomically(transactionsFile, transactionLines);
    }

    @Override
    public List<Account> loadAll() throws IOException {
        if (!Files.exists(accountsFile)) {
            return List.of();
        }
        Map<String, List<Transaction>> historyByCard = loadTransactions();
        List<Account> accounts = new ArrayList<>();
        for (String line : dataLines(accountsFile)) {
            String[] f = line.split(",", -1);
            // A placeholder PIN/balance is given here; restoreState() then sets the real saved values.
            Account account = switch (f[0]) {
                case "Savings" -> new SavingsAccount(f[1], f[2], "0000", 0);
                case "Current" -> new CurrentAccount(f[1], f[2], "0000", 0);
                default -> throw new IOException("Unknown account type: " + f[0]);
            };
            account.restoreState(f[3], Long.parseLong(f[4]), Boolean.parseBoolean(f[5]),
                    Integer.parseInt(f[6]), Long.parseLong(f[7]),
                    f[8].isEmpty() ? null : LocalDate.parse(f[8]),
                    historyByCard.getOrDefault(f[1], List.of()));
            accounts.add(account);
        }
        return accounts;
    }

    /** Reads all transactions and groups them by card number (Streams + groupingBy). */
    private Map<String, List<Transaction>> loadTransactions() throws IOException {
        if (!Files.exists(transactionsFile)) {
            return Map.of();
        }
        return dataLines(transactionsFile).stream()
                .map(line -> line.split(",", -1))
                .collect(Collectors.groupingBy(
                        f -> f[0],
                        Collectors.mapping(f -> new Transaction(f[1], TransactionType.valueOf(f[2]),
                                Long.parseLong(f[3]), Long.parseLong(f[4]),
                                LocalDateTime.parse(f[5]), f[6]), Collectors.toList())));
    }

    /** All non-empty lines except the header. */
    private static List<String> dataLines(Path file) throws IOException {
        return Files.readAllLines(file).stream()
                .skip(1)
                .filter(line -> !line.isBlank())
                .toList();
    }

    /** Writes to a temporary file first, then swaps it in, so a crash cannot leave half a file. */
    private static void writeAtomically(Path target, List<String> lines) throws IOException {
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.write(temp, lines);
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
    }

    /** Commas and line breaks would break the CSV format, so they are replaced. */
    private static String clean(String text) {
        return text.replace(',', ' ').replace('\n', ' ').replace('\r', ' ');
    }
}
