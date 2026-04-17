package com.example.finance.model;

import java.time.LocalDate;

public class Transaction {
    private final int id;
    private final String title;
    private final long amount;
    private final TransactionType type;
    private final LocalDate transactionDate;
    private final String note;
    private final boolean softDeleted;

    public Transaction(int id, String title, long amount, TransactionType type, LocalDate transactionDate, String note, boolean softDeleted) {
        this.id = id;
        this.title = title;
        this.amount = amount;
        this.type = type;
        this.transactionDate = transactionDate;
        this.note = note;
        this.softDeleted = softDeleted;
    }

    public Transaction(int id, String title, long amount, TransactionType type, LocalDate transactionDate, String note) {
        this(id, title, amount, type, transactionDate, note, false);
    }

    public Transaction(String title, long amount, TransactionType type, LocalDate transactionDate, String note) {
        this(0, title, amount, type, transactionDate, note, false);
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public long getAmount() { return amount; }
    public TransactionType getType() { return type; }
    public LocalDate getTransactionDate() { return transactionDate; }
    public String getNote() { return note; }
    public boolean isSoftDeleted() { return softDeleted; }
}
