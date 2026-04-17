package com.example.finance.dao;

import com.example.finance.model.Transaction;
import com.example.finance.model.TransactionType;
import com.example.finance.model.Settlement;
import com.example.finance.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TransactionDAO {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    public TransactionDAO() {
        initializeSchema();
    }

    public void insert(Transaction t) throws SQLException {
        String sql = "INSERT INTO transactions (title, amount, type, transaction_date, note) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, t.getTitle());
            stmt.setLong(2, t.getAmount());
            stmt.setString(3, t.getType().name());
            stmt.setString(4, t.getTransactionDate().toString());
            stmt.setString(5, t.getNote());
            stmt.executeUpdate();
        }
    }

    public void update(Transaction t) throws SQLException {
        String sql = "UPDATE transactions SET title = ?, amount = ?, type = ?, transaction_date = ?, note = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, t.getTitle());
            stmt.setLong(2, t.getAmount());
            stmt.setString(3, t.getType().name());
            stmt.setString(4, t.getTransactionDate().toString());
            stmt.setString(5, t.getNote());
            stmt.setInt(6, t.getId());
            stmt.executeUpdate();
        }
    }

    public void deleteById(int id) throws SQLException {
        String sql = "DELETE FROM transactions WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        }
    }

    public void softDeleteByIds(List<Integer> ids) throws SQLException {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        StringBuilder sql = new StringBuilder("UPDATE transactions SET is_soft_deleted = 1 WHERE id IN (");
        for (int index = 0; index < ids.size(); index++) {
            if (index > 0) {
                sql.append(", ");
            }
            sql.append("?");
        }
        sql.append(")");
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int index = 0; index < ids.size(); index++) {
                stmt.setInt(index + 1, ids.get(index));
            }
            stmt.executeUpdate();
        }
    }

    public List<Transaction> findByDateRange(LocalDate fromDate, LocalDate toDate) throws SQLException {
        List<Transaction> transactions = new ArrayList<>();
        String sql = "SELECT id, title, amount, type, transaction_date, note, is_soft_deleted "
                + "FROM transactions "
                + "WHERE transaction_date BETWEEN ? AND ? "
                + "ORDER BY transaction_date ASC, id ASC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, fromDate.toString());
            stmt.setString(2, toDate.toString());
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                int id = rs.getInt("id");
                String title = rs.getString("title");
                long amount = rs.getLong("amount");
                TransactionType type = TransactionType.valueOf(rs.getString("type"));
                LocalDate date = parseTransactionDate(rs.getString("transaction_date"));
                String note = rs.getString("note");
                boolean softDeleted = rs.getInt("is_soft_deleted") == 1;
                transactions.add(new Transaction(id, title, amount, type, date, note, softDeleted));
            }
        }
        return transactions;
    }

    public LocalDate findEarliestTransactionDate() throws SQLException {
        return findBoundaryDate("MIN");
    }

    public LocalDate findLatestTransactionDate() throws SQLException {
        return findBoundaryDate("MAX");
    }

    public int insertSettlement(Settlement settlement, List<Integer> transactionIds) throws SQLException {
        String insertSettlementSql = "INSERT INTO settlements (title, total_amount, transaction_count, start_date, end_date, last_transaction_date, last_transaction_id, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String insertItemSql = "INSERT INTO settlement_items (settlement_id, transaction_id) VALUES (?, ?)";
        String lastInsertIdSql = "SELECT last_insert_rowid()";
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement settlementStmt = conn.prepareStatement(insertSettlementSql);
                 PreparedStatement itemStmt = conn.prepareStatement(insertItemSql);
                 PreparedStatement lastInsertIdStmt = conn.prepareStatement(lastInsertIdSql)) {
                settlementStmt.setString(1, settlement.getTitle());
                settlementStmt.setLong(2, settlement.getTotalAmount());
                settlementStmt.setInt(3, settlement.getTransactionCount());
                settlementStmt.setString(4, settlement.getStartDate().toString());
                settlementStmt.setString(5, settlement.getEndDate().toString());
                settlementStmt.setString(6, settlement.getLastTransactionDate().toString());
                settlementStmt.setInt(7, settlement.getLastTransactionId());
                settlementStmt.setString(8, settlement.getCreatedAt().format(DATE_TIME_FORMATTER));
                settlementStmt.executeUpdate();

                ResultSet generatedKeys = lastInsertIdStmt.executeQuery();
                if (!generatedKeys.next()) {
                    throw new SQLException("Failed to create settlement record");
                }

                int settlementId = generatedKeys.getInt(1);
                for (Integer transactionId : transactionIds) {
                    itemStmt.setInt(1, settlementId);
                    itemStmt.setInt(2, transactionId);
                    itemStmt.addBatch();
                }
                itemStmt.executeBatch();
                conn.commit();
                return settlementId;
            } catch (SQLException exception) {
                conn.rollback();
                throw exception;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<Settlement> findAllSettlements() throws SQLException {
        List<Settlement> settlements = new ArrayList<>();
        String sql = "SELECT id, title, total_amount, transaction_count, start_date, end_date, last_transaction_date, last_transaction_id, created_at "
                + "FROM settlements ORDER BY created_at DESC, id DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                settlements.add(new Settlement(
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getLong("total_amount"),
                        rs.getInt("transaction_count"),
                        parseTransactionDate(rs.getString("start_date")),
                        parseTransactionDate(rs.getString("end_date")),
                        parseTransactionDate(rs.getString("last_transaction_date")),
                        rs.getInt("last_transaction_id"),
                        parseCreatedAt(rs.getString("created_at"))
                ));
            }
        }
        return settlements;
    }

    public Set<Integer> findSettlementTransactionIds(int settlementId) throws SQLException {
        Set<Integer> ids = new HashSet<>();
        String sql = "SELECT transaction_id FROM settlement_items WHERE settlement_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, settlementId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                ids.add(rs.getInt("transaction_id"));
            }
        }
        return ids;
    }

    public List<Transaction> findTransactionsBySettlement(int settlementId) throws SQLException {
        List<Transaction> transactions = new ArrayList<>();
        String sql = "SELECT t.id, t.title, t.amount, t.type, t.transaction_date, t.note, t.is_soft_deleted "
                + "FROM transactions t "
                + "JOIN settlement_items si ON si.transaction_id = t.id "
                + "WHERE si.settlement_id = ? "
                + "ORDER BY t.transaction_date ASC, t.id ASC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, settlementId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                transactions.add(new Transaction(
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getLong("amount"),
                        TransactionType.valueOf(rs.getString("type")),
                        parseTransactionDate(rs.getString("transaction_date")),
                        rs.getString("note"),
                        rs.getInt("is_soft_deleted") == 1
                ));
            }
        }
        return transactions;
    }

    public void deleteSettlementById(int settlementId) throws SQLException {
        String deleteItemsSql = "DELETE FROM settlement_items WHERE settlement_id = ?";
        String deleteSettlementSql = "DELETE FROM settlements WHERE id = ?";
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement deleteItemsStmt = conn.prepareStatement(deleteItemsSql);
                 PreparedStatement deleteSettlementStmt = conn.prepareStatement(deleteSettlementSql)) {
                deleteItemsStmt.setInt(1, settlementId);
                deleteItemsStmt.executeUpdate();
                deleteSettlementStmt.setInt(1, settlementId);
                deleteSettlementStmt.executeUpdate();
                conn.commit();
            } catch (SQLException exception) {
                conn.rollback();
                throw exception;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private void initializeSchema() {
        String sql = "CREATE TABLE IF NOT EXISTS transactions ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title TEXT NOT NULL, "
                + "amount INTEGER NOT NULL CHECK (amount >= 0), "
                + "type TEXT NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')), "
                + "transaction_date TEXT NOT NULL, "
                + "note TEXT, "
                + "is_soft_deleted INTEGER NOT NULL DEFAULT 0"
                + ")";
        String settlementSql = "CREATE TABLE IF NOT EXISTS settlements ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title TEXT NOT NULL, "
                + "total_amount INTEGER NOT NULL, "
                + "transaction_count INTEGER NOT NULL, "
                + "start_date TEXT NOT NULL, "
                + "end_date TEXT NOT NULL, "
                + "last_transaction_date TEXT NOT NULL, "
                + "last_transaction_id INTEGER NOT NULL, "
                + "created_at TEXT NOT NULL"
                + ")";
        String settlementItemSql = "CREATE TABLE IF NOT EXISTS settlement_items ("
                + "settlement_id INTEGER NOT NULL, "
                + "transaction_id INTEGER NOT NULL, "
                + "PRIMARY KEY (settlement_id, transaction_id), "
                + "FOREIGN KEY (settlement_id) REFERENCES settlements(id) ON DELETE CASCADE, "
                + "FOREIGN KEY (transaction_id) REFERENCES transactions(id) ON DELETE CASCADE"
                + ")";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             PreparedStatement settlementStmt = conn.prepareStatement(settlementSql);
             PreparedStatement settlementItemStmt = conn.prepareStatement(settlementItemSql)) {
            stmt.execute();
            settlementStmt.execute();
            settlementItemStmt.execute();
            ensureSoftDeleteColumn(conn);
            normalizeLegacyTransactionDates(conn);
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to initialize database schema", exception);
        }
    }

    private void ensureSoftDeleteColumn(Connection conn) throws SQLException {
        String pragmaSql = "PRAGMA table_info(transactions)";
        try (PreparedStatement stmt = conn.prepareStatement(pragmaSql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                if ("is_soft_deleted".equalsIgnoreCase(rs.getString("name"))) {
                    return;
                }
            }
        }

        try (PreparedStatement stmt = conn.prepareStatement(
                "ALTER TABLE transactions ADD COLUMN is_soft_deleted INTEGER NOT NULL DEFAULT 0")) {
            stmt.execute();
        }
    }

    private void normalizeLegacyTransactionDates(Connection conn) throws SQLException {
        String selectSql = "SELECT id, transaction_date FROM transactions "
                + "WHERE transaction_date GLOB '[0-9]*' AND length(transaction_date) >= 10";
        String updateSql = "UPDATE transactions SET transaction_date = ? WHERE id = ?";
        try (PreparedStatement selectStmt = conn.prepareStatement(selectSql);
             ResultSet rs = selectStmt.executeQuery();
             PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
            while (rs.next()) {
                int id = rs.getInt("id");
                String rawValue = rs.getString("transaction_date");
                LocalDate normalizedDate = parseTransactionDate(rawValue);
                updateStmt.setString(1, normalizedDate.toString());
                updateStmt.setInt(2, id);
                updateStmt.addBatch();
            }
            updateStmt.executeBatch();
        }
    }

    private LocalDate parseTransactionDate(String rawValue) throws SQLException {
        if (rawValue == null || rawValue.isBlank()) {
            throw new SQLException("transaction_date is empty");
        }
        try {
            return LocalDate.parse(rawValue);
        } catch (DateTimeParseException ignored) {
            try {
                long epochMillis = Long.parseLong(rawValue);
                return Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate();
            } catch (NumberFormatException exception) {
                throw new SQLException("Unsupported transaction_date format: " + rawValue, exception);
            }
        }
    }

    private LocalDate findBoundaryDate(String aggregateFunction) throws SQLException {
        String sql = "SELECT " + aggregateFunction + "(transaction_date) AS boundary_date "
                + "FROM transactions WHERE is_soft_deleted = 0";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            String rawValue = rs.getString("boundary_date");
            if (rawValue == null || rawValue.isBlank()) {
                return null;
            }
            return parseTransactionDate(rawValue);
        }
    }

    private LocalDateTime parseCreatedAt(String rawValue) throws SQLException {
        if (rawValue == null || rawValue.isBlank()) {
            throw new SQLException("created_at is empty");
        }
        try {
            return LocalDateTime.parse(rawValue, DATE_TIME_FORMATTER);
        } catch (DateTimeParseException ignored) {
            try {
                long epochMillis = Long.parseLong(rawValue);
                return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault());
            } catch (NumberFormatException exception) {
                throw new SQLException("Unsupported created_at format: " + rawValue, exception);
            }
        }
    }
}
