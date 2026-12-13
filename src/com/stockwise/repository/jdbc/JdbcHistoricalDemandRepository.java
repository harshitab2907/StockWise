package com.stockwise.repository.jdbc;

import com.stockwise.exception.DatabaseException;
import com.stockwise.model.HistoricalDemand;
import com.stockwise.repository.HistoricalDemandRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of HistoricalDemandRepository.
 * Assigned to: Janvi / Harshita
 */
public class JdbcHistoricalDemandRepository implements HistoricalDemandRepository {

    private final DatabaseManager dbManager;

    public JdbcHistoricalDemandRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    @Override
    public synchronized HistoricalDemand save(HistoricalDemand demand) {
        if (demand == null) {
            throw new IllegalArgumentException("Cannot save null historical demand.");
        }
        if (existsByItemIdAndYearMonth(demand.getItemId(), demand.getYearMonth())) {
            String sql = "UPDATE historical_demands SET consumed_quantity = ?, remarks = ? " +
                    "WHERE LOWER(item_id) = ? AND demand_year_month = ?";
            try (Connection conn = dbManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, demand.getConsumedQuantity());
                ps.setString(2, demand.getRemarks());
                ps.setString(3, demand.getItemId().trim().toLowerCase());
                ps.setString(4, demand.getYearMonth().toString());
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new DatabaseException("Failed to update historical demand: " + e.getMessage(), e);
            }
        } else {
            String sql = "INSERT INTO historical_demands (id, item_id, demand_year_month, consumed_quantity, remarks) " +
                    "VALUES (?, ?, ?, ?, ?)";
            try (Connection conn = dbManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, demand.getId());
                ps.setString(2, demand.getItemId());
                ps.setString(3, demand.getYearMonth().toString());
                ps.setInt(4, demand.getConsumedQuantity());
                ps.setString(5, demand.getRemarks());
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new DatabaseException("Failed to insert historical demand: " + e.getMessage(), e);
            }
        }
        return demand;
    }

    @Override
    public synchronized Optional<HistoricalDemand> findByItemIdAndYearMonth(String itemId, YearMonth yearMonth) {
        if (itemId == null || yearMonth == null) return Optional.empty();
        String sql = "SELECT * FROM historical_demands WHERE LOWER(item_id) = ? AND demand_year_month = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemId.trim().toLowerCase());
            ps.setString(2, yearMonth.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query historical demand: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public synchronized List<HistoricalDemand> findByItemId(String itemId) {
        if (itemId == null) return Collections.emptyList();
        String sql = "SELECT * FROM historical_demands WHERE LOWER(item_id) = ? ORDER BY demand_year_month ASC";
        List<HistoricalDemand> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemId.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch historical demands for item: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public synchronized List<HistoricalDemand> findAll() {
        String sql = "SELECT * FROM historical_demands ORDER BY item_id ASC, demand_year_month ASC";
        List<HistoricalDemand> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch all historical demands: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public synchronized boolean existsByItemIdAndYearMonth(String itemId, YearMonth yearMonth) {
        return findByItemIdAndYearMonth(itemId, yearMonth).isPresent();
    }

    @Override
    public synchronized int count() {
        String sql = "SELECT COUNT(*) FROM historical_demands";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count historical demands: " + e.getMessage(), e);
        }
    }

    private HistoricalDemand mapRow(ResultSet rs) throws SQLException {
        return new HistoricalDemand(
                rs.getString("id"),
                rs.getString("item_id"),
                YearMonth.parse(rs.getString("demand_year_month")),
                rs.getInt("consumed_quantity"),
                rs.getString("remarks")
        );
    }
}

