package com.stockwise.repository.jdbc;

import com.stockwise.exception.DatabaseException;
import com.stockwise.model.Inventory;
import com.stockwise.repository.InventoryRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of InventoryRepository using PreparedStatement and ResultSet mapping.
 * Assigned to: Janvi / Anmol
 */
public class JdbcInventoryRepository implements InventoryRepository {

    private final DatabaseManager dbManager;

    public JdbcInventoryRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    @Override
    public synchronized Inventory save(Inventory item) {
        if (item == null) {
            throw new IllegalArgumentException("Cannot save null inventory item.");
        }
        if (existsById(item.getItemId())) {
            String sql = "UPDATE inventory SET item_name = ?, category = ?, description = ?, " +
                    "available_quantity = ?, price = ?, minimum_stock = ?, date_added = ? WHERE item_id = ?";
            try (Connection conn = dbManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, item.getItemName());
                ps.setString(2, item.getCategory());
                ps.setString(3, item.getDescription());
                ps.setInt(4, item.getAvailableQuantity());
                ps.setDouble(5, item.getPrice());
                ps.setInt(6, item.getMinimumStock());
                ps.setString(7, item.getDateAdded().toString());
                ps.setString(8, item.getItemId());
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new DatabaseException("Failed to update inventory item via JDBC: " + e.getMessage(), e);
            }
        } else {
            String sql = "INSERT INTO inventory (item_id, item_name, category, description, " +
                    "available_quantity, price, minimum_stock, date_added) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = dbManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, item.getItemId());
                ps.setString(2, item.getItemName());
                ps.setString(3, item.getCategory());
                ps.setString(4, item.getDescription());
                ps.setInt(5, item.getAvailableQuantity());
                ps.setDouble(6, item.getPrice());
                ps.setInt(7, item.getMinimumStock());
                ps.setString(8, item.getDateAdded().toString());
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new DatabaseException("Failed to insert inventory item via JDBC: " + e.getMessage(), e);
            }
        }
        return item;
    }

    @Override
    public synchronized Optional<Inventory> findById(String itemId) {
        if (itemId == null) return Optional.empty();
        String sql = "SELECT * FROM inventory WHERE item_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query inventory item by ID: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public synchronized List<Inventory> findAll() {
        String sql = "SELECT * FROM inventory ORDER BY item_id ASC";
        List<Inventory> items = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch all inventory items: " + e.getMessage(), e);
        }
        return items;
    }

    @Override
    public synchronized List<Inventory> findByNameContaining(String name) {
        if (name == null || name.trim().isEmpty()) return Collections.emptyList();
        String sql = "SELECT * FROM inventory WHERE LOWER(item_name) LIKE ?";
        List<Inventory> items = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + name.trim().toLowerCase() + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to search inventory by name: " + e.getMessage(), e);
        }
        return items;
    }

    @Override
    public synchronized List<Inventory> findByCategory(String category) {
        if (category == null || category.trim().isEmpty()) return Collections.emptyList();
        String sql = "SELECT * FROM inventory WHERE LOWER(category) = ?";
        List<Inventory> items = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to search inventory by category: " + e.getMessage(), e);
        }
        return items;
    }

    @Override
    public synchronized boolean deleteById(String itemId) {
        if (itemId == null) return false;
        String sql = "DELETE FROM inventory WHERE item_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemId.trim());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete inventory item: " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized boolean existsById(String itemId) {
        if (itemId == null) return false;
        String sql = "SELECT 1 FROM inventory WHERE item_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to check inventory existence: " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized int count() {
        String sql = "SELECT COUNT(*) FROM inventory";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count inventory items: " + e.getMessage(), e);
        }
    }

    private Inventory mapRow(ResultSet rs) throws SQLException {
        return new Inventory(
                rs.getString("item_id"),
                rs.getString("item_name"),
                rs.getString("category"),
                rs.getString("description"),
                rs.getInt("available_quantity"),
                rs.getDouble("price"),
                rs.getInt("minimum_stock"),
                LocalDate.parse(rs.getString("date_added"))
        );
    }
}

