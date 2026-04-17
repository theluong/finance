# Personal Finance Tracker

A JavaFX desktop application for tracking daily income and expenses. This app allows users to manage financial transactions, categorize them as income or expenses, add notes, and perform settlements for specific periods.

## Features

- **Add/Edit/Delete Transactions**: Input transaction details including title, amount, type (Income/Expense), date, and notes.
- **Soft Delete**: Mark transactions as deleted without permanently removing them.
- **Transaction Filtering**: View transactions by date range.
- **Settlements**: Group transactions into settlements for reporting and summary.
- **Database Persistence**: Uses SQLite for local data storage.
- **Modern UI**: Built with JavaFX, enhanced with ControlsFX and BootstrapFX for a polished interface.

## Tech Stack

- **Java**: 11
- **JavaFX**: 17.0.14 (for UI)
- **Database**: SQLite 3.44.0.0 (via JDBC)
- **Build Tool**: Maven
- **UI Libraries**:
  - ControlsFX 11.2.1
  - BootstrapFX 0.4.0
- **Logging**: SLF4J 2.0.13
- **Testing**: JUnit 5.12.1

## Project Structure

```
finance/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/example/finance/
│   │   │       ├── dao/          # Data Access Objects (e.g., TransactionDAO)
│   │   │       ├── model/        # Model classes (e.g., Transaction, Settlement)
│   │   │       ├── service/      # Business logic services
│   │   │       ├── util/         # Utilities (e.g., DBUtil)
│   │   │       └── HelloApplication.java  # Main JavaFX application class
│   │   └── resources/
│   │       └── com/example/finance/  # FXML files, stylesheets, etc.
│   └── README.md  # Old project description
├── target/                        # Build output
├── scripts/
│   └── package-linux.sh           # Packaging script for Linux
├── pom.xml                        # Maven configuration
├── mvnw / mvnw.cmd                # Maven wrapper
├── finance-tracker.db             # SQLite database file
└── README.md                      # This file
```

## Database Schema

The application uses SQLite with the following tables:

- **transactions**: Stores individual transactions.
  - id (INTEGER PRIMARY KEY)
  - title (TEXT)
  - amount (INTEGER)
  - type (TEXT: 'INCOME' or 'EXPENSE')
  - transaction_date (TEXT)
  - note (TEXT)
  - is_soft_deleted (INTEGER)

- **settlements**: Stores settlement summaries.
  - id (INTEGER PRIMARY KEY)
  - title (TEXT)
  - total_amount (INTEGER)
  - transaction_count (INTEGER)
  - start_date (TEXT)
  - end_date (TEXT)
  - last_transaction_date (TEXT)
  - last_transaction_id (INTEGER)
  - created_at (TEXT)

- **settlement_items**: Links settlements to transactions.
  - settlement_id (INTEGER)
  - transaction_id (INTEGER)

## Prerequisites

- Java 11 or higher
- Maven (or use the included Maven wrapper `mvnw`)

## Building the Application

### Option 1: Using Maven Wrapper (Recommended)

1. Clone or navigate to the project directory.
2. Run the build:

   ```bash
   ./mvnw clean compile
   ```

3. To run the application:

   ```bash
   ./mvnw javafx:run
   ```

### Option 2: Using Maven Directly

If you have Maven installed:

```bash
mvn clean compile
mvn javafx:run
```

### Building a Portable Linux App Image

For a self-contained application image:

```bash
./scripts/package-linux.sh
```

This creates:
- `target/FinanceTracker/`: Portable app directory
- `dist/run-finance-tracker.sh`: Launcher script
- `dist/FinanceTracker.desktop`: Desktop entry for app menus

To run the packaged app:

```bash
./target/FinanceTracker/bin/FinanceTracker
```

Or use the launcher script:

```bash
./dist/run-finance-tracker.sh
```

To add to Linux app menu:

```bash
mkdir -p ~/.local/share/applications
cp dist/FinanceTracker.desktop ~/.local/share/applications/
```

## Running Tests

```bash
./mvnw test
```

## Data Storage

- The SQLite database file `finance-tracker.db` is created in the project root or current working directory.
- Transactions are stored with dates in ISO format (YYYY-MM-DD).
- Soft-deleted transactions are marked but not removed, allowing recovery if needed.

## Architecture

The application follows a layered architecture:

- **UI Layer**: JavaFX controllers and FXML for user interface.
- **Service Layer**: Business logic (e.g., transaction processing).
- **DAO Layer**: Data access using JDBC for SQLite.
- **Model Layer**: POJOs for data representation.

## Contributing

1. Fork the repository.
2. Create a feature branch.
3. Make changes and add tests.
4. Run tests and ensure the app builds.
5. Submit a pull request.

## License

This project is licensed under the MIT License - see the LICENSE file for details.

## Notes

- The app is designed for desktop use on Linux (and potentially other platforms via JavaFX).
- Ensure JavaFX modules are available in your Java installation.
- For development, use an IDE like IntelliJ IDEA or Eclipse with JavaFX support.</content>
<parameter name="filePath">/home/luongnt/IdeaProjects/finance/README.md
