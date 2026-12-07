# Smart ATM — Architecture

> **AI-generated draft.** Review it against the current code and your assignment requirements before submitting or presenting it.

## Component overview

The application is a small, layered Java program. `Main` starts the demo, `BankService` coordinates operations, model classes enforce account rules, and a repository reads and writes CSV files.

```mermaid
flowchart TD
    Main[Main: preset console demo] --> Bank[BankService]
    Main --> Demo[DemoData: initial accounts]
    Bank --> Account[Account model]
    Account --> Savings[SavingsAccount]
    Account --> Current[CurrentAccount]
    Bank --> Cash[CashDispenser]
    Bank --> Repo[AccountRepository]
    Repo --> Csv[CsvAccountRepository]
    Csv --> Accounts[(data/accounts.csv)]
    Csv --> Transactions[(data/transactions.csv)]
```

## Responsibilities

| Component | Responsibility |
| --- | --- |
| `Main` | Creates the service and repository, loads accounts, then runs a fixed demonstration. |
| `BankService` | Handles login, deposit, withdrawal, transfer, mini statements, and persistence calls. |
| `Account` | Stores account state and applies shared PIN, balance, limit, fee, and history rules. |
| `SavingsAccount` | Defines the savings minimum balance, withdrawal limit, and fee policy. |
| `CurrentAccount` | Defines the current-account withdrawal limit and flat withdrawal fee. |
| `CashDispenser` | Plans exact note combinations from its available stock and updates the stock after dispensing. |
| `AccountRepository` | Defines the interface for loading and saving accounts. |
| `CsvAccountRepository` | Implements account and transaction storage using CSV files. |
| `DemoData` | Supplies initial accounts when no saved account data is available. |

## Withdrawal flow

```mermaid
sequenceDiagram
    participant M as Main
    participant B as BankService
    participant C as CashDispenser
    participant A as Account
    participant R as CSV repository
    M->>B: withdraw(account, amount)
    B->>C: planDispense(amount)
    C-->>B: exact note plan or error
    B->>A: withdraw(amount)
    A-->>B: updated balance or account-rule error
    B->>C: dispense(note plan)
    B->>R: save current accounts and transactions
    B-->>M: note plan
```

The note plan is calculated before the account is debited. If planning or the account withdrawal fails, the cash stock is not reduced. A successful withdrawal updates the balance, records a transaction, removes the notes from the dispenser, and saves account data.

## Startup and persistence flow

At startup, `Main` passes the demo accounts to `BankService.loadAccounts`. If saved accounts are present, they are loaded from `data/accounts.csv`; otherwise the supplied demo accounts are used and saved. Transaction history is loaded from `data/transactions.csv` and associated with accounts by card number.

The cash dispenser is constructed with its default stock in `Main`. That stock exists only in memory and is reset when the program starts again.

## Package layout

```text
src/main/java/com/smartatm/
├── Main.java
├── exception/       Custom ATM and account exceptions
├── model/           Accounts and transaction data
├── repository/      CSV persistence and initial demo data
├── service/         BankService and CashDispenser
└── ui/              Reserved for a future user interface

src/test/java/com/smartatm/
├── model/           Account behavior tests
├── repository/      CSV persistence tests
└── service/         Bank and cash-dispenser tests
```
