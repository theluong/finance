package com.example.finance.model;

import java.time.LocalDate;

public class TransactionRow {
    private final int id;
    private final LocalDate transactionDate;
    private final String title;
    private final TransactionType type;
    private final String typeLabel;
    private final long amount;
    private final String note;
    private final long runningBalance;
    private final boolean softDeleted;

    public TransactionRow(int id, LocalDate transactionDate, String title, TransactionType type, String typeLabel, long amount, String note, long runningBalance, boolean softDeleted) {
        this.id = id;
        this.transactionDate = transactionDate;
        this.title = title;
        this.type = type;
        this.typeLabel = typeLabel;
        this.amount = amount;
        this.note = note;
        this.runningBalance = runningBalance;
        this.softDeleted = softDeleted;
    }

    public int getId() {
        return id;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public String getTitle() {
        return title;
    }

    public TransactionType getType() {
        return type;
    }

    public String getTypeLabel() {
        return typeLabel;
    }

    public long getAmount() {
        return amount;
    }

    public String getNote() {
        return note;
    }

    public long getRunningBalance() {
        return runningBalance;
    }

    public boolean isSoftDeleted() {
        return softDeleted;
    }
}
