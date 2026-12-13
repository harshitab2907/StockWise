package com.stockwise.repository.jdbc;

import com.stockwise.exception.DatabaseException;
import com.stockwise.model.StockHistory;
import com.stockwise.model.TransactionType;
import com.stockwise.repository.StockHistoryRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * JDBC implementation of StockHistoryRepository using PreparedStatement and ResultSet mapping.
 * Assigned to: Janvi / Anmol
 */
public class JdbcStockHistoryRepository implements StockHistoryRepository {

    private final DatabaseManager dbManager;

    public JdbcStockHistoryRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    @Override
    public synchronized StockHistory save(StockHistory history) {
        if (history == null) {
            throw new IllegalArgumentException("Cannot save null stock history.");
        }
        String sql = "INSERT INTO stock_history (history_id, item_id, transaction_type, quantity_changed, " +
                "transaction_date, remarks) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, history.getHistoryId());
            ps.setString(2, history.getItemId());
            ps.setString(3, history.getTransactionType().name());
            ps.setInt(4, history.getQuantityChanged());
            ps.setString(5, history.getTransactionDate().toString());
            ps.setString(6, history.getRemarks());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to insert stock history: " + e.getMessage(), e);
        }
        return history;
    }

    @Override
    public synchronized List<StockHistory> findAll() {
        String sql = "SELECT * FROM stock_history ORDER BY transaction_date DESC, history_id DESC";
        List<StockHistory> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch stock history: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public synchronized List<StockHistory> findByItemId(String itemId) {
        if (itemId == null) return Collections.emptyList();
        String sql = "SELECT * FROM stock_history WHERE LOWER(item_id) = ? ORDER BY transaction_date DESC, history_id DESC";
        List<StockHistory> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemId.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch stock history for item: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public synchronized List<StockHistory> findRecent(int limit) {
        if (limit <= 0) return Collections.emptyList();
        String sql = "SELECT * FROM stock_history ORDER BY transaction_date DESC, history_id DESC LIMIT ?";
        List<StockHistory> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch recent stock history: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public synchronized int count() {
        String sql = "SELECT COUNT(*) FROM stock_history";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count stock history: " + e.getMessage(), e);
        }
    }

    private StockHistory mapRow(ResultSet rs) throws SQLException {
        return new StockHistory(
                rs.getString("history_id"),
                rs.getString("item_id"),
                TransactionType.valueOf(rs.getString("transaction_type")),
                rs.getInt("quantity_changed"),
                LocalDate.parse(rs.getString("transaction_date")),
                rs.getString("remarks")
        );
    }
}

