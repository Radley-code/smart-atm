# Smart ATM — Data and Testing Notes

> **AI-generated draft.** Review it against the current code and your assignment requirements before submitting or presenting it.

## CSV files

The prototype stores its local data in the `data/` directory.

### `accounts.csv`

The header defines these columns:

| Column | Meaning |
| --- | --- |
| `type` | `Savings` or `Current`, used to rebuild the account subtype. |
| `cardNumber` | Demo card identifier. |
| `owner` | Account holder name. |
| `pinHash` | SHA-256 hash of the card number and PIN; the plain PIN is not written to this CSV. |
| `balance` | Account balance as a whole number of FCFA. |
| `locked` | Whether PIN failures have locked the account. |
| `failedAttempts` | Consecutive failed PIN attempts. |
| `withdrawnToday` | Amount withdrawn during the current daily-limit period. |
| `lastWithdrawalDate` | Date of the most recent withdrawal, if present. |

### `transactions.csv`

Each transaction row stores the card number, transaction ID, type, amount, balance after the operation, timestamp, and a short description. The repository uses the card number to reconnect transaction history to its account.

Balances and transaction amounts are represented as integer FCFA values; the prototype does not model fractional currency units.

## PIN handling note

The application hashes the PIN together with the card number using SHA-256 before saving it. This avoids storing a plain PIN in `accounts.csv`, but it is only a demonstration approach. A four-digit PIN and a fast hash are not suitable protection for a real banking system. Do not use the demo accounts or credentials for real accounts.

## Test coverage

Tests are under `src/test/java/com/smartatm/`:

- `model/AccountTest.java` covers deposits, withdrawals, balance rules, PIN locking, PIN changes, and transaction history.
- `service/CashDispenserTest.java` covers note selection, unavailable cash, backtracking, and stock reduction.
- `service/BankServiceTest.java` covers login, withdrawal, transfer, and failure behavior.
- `repository/CsvAccountRepositoryTest.java` covers saving and reloading account state and transactions.

Run the suite from the project root:

```powershell
mvn test
```

These notes describe the test cases in the repository; they do not claim that the tests have passed in every environment.
