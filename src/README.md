# Project: Personal Finance Tracker (Java Desktop App)

## Goal

Build a Java desktop application to track daily transactions. The app allows users to input an amount, store it in a database, display a list of transactions, and calculate a running total.

---

## Tech Stack

* Java 17+
* JavaFX (UI)
* JDBC (Database connection)
* MySQL (or SQLite)

---

## Functional Requirements

### 1. Add Transaction

* User inputs an amount (integer)
* When clicking "Add":

    * Save to database
    * Use current date (`LocalDate.now()`)

---

### 2. Display Transactions

* Show all transactions in a table
* Columns:

    * Date
    * Amount
    * Running Total (calculated dynamically)

---

### 3. Running Total Logic

* Sort transactions by date ascending
* Calculate cumulative sum:

  ```
  total += amount
  ```
* Display running total per row

---

### 4. Database Schema

Table: `transactions`

```
id INT AUTO_INCREMENT PRIMARY KEY
amount INT NOT NULL
created_date DATE NOT NULL
```

---

### 5. Architecture

Use layered architecture:

* UI (JavaFX)
* Service (business logic)
* DAO (JDBC)

---

### 6. Classes to Implement

#### Transaction (Model)

* int id
* int amount
* LocalDate createdDate

---

#### DBUtil

* static method: getConnection()

---

#### TransactionDAO

* insert(Transaction t)
* List<Transaction> findAll()

---

#### TransactionService

* addTransaction(int amount)
* getAllTransactions()

---

#### MainApp (JavaFX)

* TextField for amount input
* Button "Add"
* TableView for displaying transactions
* Label for total

---

### 7. UI Behavior

* After adding transaction:

    * Refresh table
    * Recalculate total
* Table sorted by date
* Show total at bottom

---

### 8. Optional Enhancements

* Add delete transaction
* Filter by date range
* Add transaction type (INCOME / EXPENSE)
* Use SQLite instead of MySQL for simplicity

---

## Notes

* Use try-with-resources for JDBC
* Handle exceptions properly
* Keep code clean and modular
* Avoid duplicate logic in UI layer

---

## Expected Outcome

A working desktop app where:

* User can input daily amounts
* Data is persisted in database
* UI displays list with running total
