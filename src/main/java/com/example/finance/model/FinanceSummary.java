package com.example.finance.model;

public class FinanceSummary {
    private final long totalIncome;
    private final long totalExpense;
    private final long balance;

    public FinanceSummary(long totalIncome, long totalExpense) {
        this.totalIncome = totalIncome;
        this.totalExpense = totalExpense;
        this.balance = totalIncome - totalExpense;
    }

    public long getTotalIncome() {
        return totalIncome;
    }

    public long getTotalExpense() {
        return totalExpense;
    }

    public long getBalance() {
        return balance;
    }
}
