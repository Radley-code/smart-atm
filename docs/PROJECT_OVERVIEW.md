# Smart ATM — Project Overview

> **AI-generated draft.** Review it against the current code and your assignment requirements before submitting or presenting it.

## Purpose

Smart ATM is a Java prototype that models common ATM operations using FCFA amounts. It demonstrates account rules, cash-note selection, transaction recording, and saving demo data to CSV files.

## Current project status

The current entry point is `com.smartatm.Main`, which runs a preset console demonstration. The project does not yet contain a graphical user interface, an interactive menu, or a separate network server. `BankService` is an in-process Java service; it is not a server.

Implemented areas include:

- Savings and current account types with different balance, withdrawal-limit, and fee rules.
- PIN verification, a three-failure card lock, and PIN changes.
- Deposits, withdrawals, transfers, and transaction history.
- Cash dispensing from a finite stock of FCFA notes.
- CSV persistence for account state and transactions.
- Demo accounts for Radley, Rejoice, Gilet, and Gabriel.
- JUnit tests for account rules, ATM services, cash dispensing, and CSV persistence.

## Technology

- Java 21 language target
- Maven for dependency management and builds
- JUnit Jupiter for tests
- CSV files for local prototype storage

JavaFX and AtlantaFX dependencies are listed in `pom.xml`, but a JavaFX application screen has not been implemented yet.

## Build and run

Run these commands from the folder containing `pom.xml`:

```powershell
mvn test
mvn compile
java -cp target/classes com.smartatm.Main
```

The first command runs the automated tests. The second compiles the application. The final command runs the preset console demonstration. Maven and a JDK 21 or later must be available on `PATH`.

## Demo data and saved data

`Main` loads `data/accounts.csv` when that file already contains saved accounts. `DemoData.seedAccounts()` supplies the initial demo accounts when no saved accounts are available. Account and transaction changes are saved under `data/`.

The cash dispenser starts with its default note stock each time the application starts; cash stock is not currently saved between runs.

## Current limitations

- The demo runs a fixed sequence of actions rather than asking for user input.
- There is no graphical ATM screen or web interface.
- There is no separate server or database; persistence is local CSV.
- Demo credentials and account records are for local development only.
- This is an educational prototype, not banking software for real accounts or money.
