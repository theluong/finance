package com.example.finance.service;

import com.example.finance.model.Settlement;
import com.example.finance.dao.TransactionDAO;
import com.example.finance.model.Transaction;
import com.example.finance.model.TransactionType;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class TransactionService {
    private final TransactionDAO dao = new TransactionDAO();

    public void addTransaction(String title, long amount, TransactionType type, LocalDate transactionDate, String note) throws SQLException {
        Transaction t = new Transaction(title, amount, type, transactionDate, note);
        dao.insert(t);
    }

    public void updateTransaction(int id, String title, long amount, TransactionType type, LocalDate transactionDate, String note) throws SQLException {
        Transaction t = new Transaction(id, title, amount, type, transactionDate, note);
        dao.update(t);
    }

    public void deleteTransaction(int id) throws SQLException {
        dao.deleteById(id);
    }

    public void softDeleteTransactions(List<Integer> ids) throws SQLException {
        dao.softDeleteByIds(ids);
    }

    public List<Transaction> getTransactions(LocalDate fromDate, LocalDate toDate) throws SQLException {
        if (fromDate == null || toDate == null) {
            throw new IllegalArgumentException("Date range is required");
        }
        if (fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("Start date must be before end date");
        }
        List<Transaction> transactions = dao.findByDateRange(fromDate, toDate);
        transactions.sort(Comparator.comparing(Transaction::getTransactionDate).thenComparing(Transaction::getId));
        return transactions;
    }

    public LocalDate getEarliestTransactionDate() throws SQLException {
        return dao.findEarliestTransactionDate();
    }

    public LocalDate getLatestTransactionDate() throws SQLException {
        return dao.findLatestTransactionDate();
    }

    public Settlement createSettlement(String title, List<Transaction> transactions) throws SQLException {
        if (transactions == null || transactions.isEmpty()) {
            throw new IllegalArgumentException("Transactions are required for settlement");
        }

        List<Transaction> sortedTransactions = transactions.stream()
                .sorted(Comparator.comparing(Transaction::getTransactionDate).thenComparing(Transaction::getId))
                .collect(Collectors.toList());

        long totalAmount = 0;
        for (Transaction transaction : sortedTransactions) {
            totalAmount += transaction.getType() == TransactionType.INCOME
                    ? transaction.getAmount()
                    : -transaction.getAmount();
        }

        Transaction firstTransaction = sortedTransactions.get(0);
        Transaction lastTransaction = sortedTransactions.get(sortedTransactions.size() - 1);
        Settlement settlement = new Settlement(
                0,
                title,
                totalAmount,
                sortedTransactions.size(),
                firstTransaction.getTransactionDate(),
                lastTransaction.getTransactionDate(),
                lastTransaction.getTransactionDate(),
                lastTransaction.getId(),
                LocalDateTime.now()
        );
        int settlementId = dao.insertSettlement(settlement, sortedTransactions.stream().map(Transaction::getId).collect(Collectors.toList()));
        return new Settlement(
                settlementId,
                title,
                totalAmount,
                sortedTransactions.size(),
                firstTransaction.getTransactionDate(),
                lastTransaction.getTransactionDate(),
                lastTransaction.getTransactionDate(),
                lastTransaction.getId(),
                settlement.getCreatedAt()
        );
    }

    public List<Settlement> getSettlements() throws SQLException {
        return dao.findAllSettlements();
    }

    public Set<Integer> getSettlementTransactionIds(int settlementId) throws SQLException {
        return dao.findSettlementTransactionIds(settlementId);
    }

    public List<Transaction> getSettlementTransactions(int settlementId) throws SQLException {
        return dao.findTransactionsBySettlement(settlementId);
    }

    public void deleteSettlement(int settlementId) throws SQLException {
        dao.deleteSettlementById(settlementId);
    }
}
