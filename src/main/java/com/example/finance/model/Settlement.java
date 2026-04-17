package com.example.finance.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Settlement {
    private final int id;
    private final String title;
    private final long totalAmount;
    private final int transactionCount;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final LocalDate lastTransactionDate;
    private final int lastTransactionId;
    private final LocalDateTime createdAt;

    public Settlement(
            int id,
            String title,
            long totalAmount,
            int transactionCount,
            LocalDate startDate,
            LocalDate endDate,
            LocalDate lastTransactionDate,
            int lastTransactionId,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.title = title;
        this.totalAmount = totalAmount;
        this.transactionCount = transactionCount;
        this.startDate = startDate;
        this.endDate = endDate;
        this.lastTransactionDate = lastTransactionDate;
        this.lastTransactionId = lastTransactionId;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public long getTotalAmount() {
        return totalAmount;
    }

    public int getTransactionCount() {
        return transactionCount;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public LocalDate getLastTransactionDate() {
        return lastTransactionDate;
    }

    public int getLastTransactionId() {
        return lastTransactionId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return title;
    }
}
