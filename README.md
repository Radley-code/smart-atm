# Smart ATM

Smart ATM is a Java console application that simulates basic banking
operations. It uses Maven, Java 21, and CSV files for persistent account and
transaction data.

## Features

- Savings and current accounts
- Card-number and PIN login
- Hashed PIN storage
- Account lock after repeated failed login attempts
- Cash withdrawals with ATM note planning
- Deposits and transfers
- Daily withdrawal limits
- Mini transaction statements
- Atomic CSV persistence
- JUnit 5 unit tests

## Demo Accounts

The accounts below are created on the first run when `data/accounts.csv` does
not contain saved accounts.

| Owner | Card number | PIN | Starting balance |
|---|---|---|---|
| Radley | 1000200030004001 | 1234 | 250,000 FCFA |
| Rejoice | 1000200030004002 | 4321 | 480,000 FCFA |
| Gilet | 1000200030004003 | 1111 | 90,000 FCFA |
| Gabriel | 1000200030004004 | 2222 | 1,200,000 FCFA |

## Requirements

- JDK 21
- Apache Maven
- Git

Check the installed tools:

```bash
java -version
mvn -version
git --version
```

## Build and Run

From the project root:

```bash
mvn test
mvn compile
java -cp target/classes com.smartatm.Main
```

The `Main` class demonstrates login and withdrawal behavior. Running it uses
the CSV files in the `data/` directory and updates account and transaction
state.

## Run Without Maven

After compiling with an IDE or Maven, use:

```bash
java -cp target/classes com.smartatm.Main
```

## Project Structure

```text
smart-atm/
├── data/
│   ├── accounts.csv
│   └── transactions.csv
├── src/
│   ├── main/java/com/smartatm/
│   └── test/java/com/smartatm/
├── pom.xml
└── README.md
```

## GitHub

The repository is already configured with this GitHub remote:

```text
https://github.com/Radley-code/smart-atm.git
```

Verify the connection:

```bash
git remote -v
git ls-remote origin
```

Before pushing for the first time, authenticate Git with GitHub using the
GitHub CLI or Git Credential Manager:

```bash
gh auth login
```

Or, if `gh` is not installed, sign in through Git Credential Manager when Git
asks for credentials. GitHub no longer accepts account passwords over HTTPS;
use your GitHub sign-in or a personal access token.

Push the current branch:

```bash
git push -u origin docs/Gabriel
```
