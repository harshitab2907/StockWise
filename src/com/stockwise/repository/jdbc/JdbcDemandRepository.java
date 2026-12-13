package com.stockwise.repository.jdbc;

import com.stockwise.exception.DatabaseException;
import com.stockwise.model.DemandRecord;
import com.stockwise.model.DemandStatus;
import com.stockwise.repository.DemandRepository;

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
 * JDBC implementation of DemandRepository using PreparedStatement and ResultSet mapping.
 * Assigned to: Janvi / Sidak
 */
public class JdbcDemandRepository implements DemandRepository {

    private final DatabaseManager dbManager;

    public JdbcDemandRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    @Override
    public synchronized DemandRecord save(DemandRecord demand) {
        if (demand == null) {
            throw new IllegalArgumentException("Cannot save null demand record.");
        }
        if (findById(demand.getDemandId()).isPresent()) {
            String sql = "UPDATE demand_records SET student_id = ?, item_id = ?, requested_quantity = ?, " +
                    "request_date = ?, status = ?, remarks = ? WHERE demand_id = ?";
            try (Connection conn = dbManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, demand.getStudentId());
                ps.setString(2, demand.getItemId());
                ps.setInt(3, demand.getRequestedQuantity());
                ps.setString(4, demand.getRequestDate().toString());
                ps.setString(5, demand.getStatus().name());
                ps.setString(6, demand.getRemarks());
                ps.setString(7, demand.getDemandId());
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new DatabaseException("Failed to update demand record: " + e.getMessage(), e);
            }
        } else {
            String sql = "INSERT INTO demand_records (demand_id, student_id, item_id, requested_quantity, " +
                    "request_date, status, remarks) VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = dbManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, demand.getDemandId());
                ps.setString(2, demand.getStudentId());
                ps.setString(3, demand.getItemId());
                ps.setInt(4, demand.getRequestedQuantity());
                ps.setString(5, demand.getRequestDate().toString());
                ps.setString(6, demand.getStatus().name());
                ps.setString(7, demand.getRemarks());
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new DatabaseException("Failed to insert demand record: " + e.getMessage(), e);
            }
        }
        return demand;
    }

    @Override
    public synchronized Optional<DemandRecord> findById(String demandId) {
        if (demandId == null) return Optional.empty();
        String sql = "SELECT * FROM demand_records WHERE demand_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, demandId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query demand record: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public synchronized List<DemandRecord> findAll() {
        return queryList("SELECT * FROM demand_records ORDER BY demand_id ASC");
    }

    @Override
    public synchronized List<DemandRecord> findByStatus(DemandStatus status) {
        if (status == null) return Collections.emptyList();
        return queryList("SELECT * FROM demand_records WHERE status = ? ORDER BY demand_id ASC", status.name());
    }

    @Override
    public synchronized List<DemandRecord> findByItemId(String itemId) {
        if (itemId == null) return Collections.emptyList();
        return queryList("SELECT * FROM demand_records WHERE LOWER(item_id) = ? ORDER BY demand_id ASC", itemId.trim().toLowerCase());
    }

    @Override
    public synchronized List<DemandRecord> findByStudentId(String studentId) {
        if (studentId == null) return Collections.emptyList();
        return queryList("SELECT * FROM demand_records WHERE LOWER(student_id) = ? ORDER BY demand_id ASC", studentId.trim().toLowerCase());
    }

    @Override
    public synchronized List<DemandRecord> findByItemIdAndStatus(String itemId, DemandStatus status) {
        if (itemId == null || status == null) return Collections.emptyList();
        return queryList("SELECT * FROM demand_records WHERE LOWER(item_id) = ? AND status = ?",
                itemId.trim().toLowerCase(), status.name());
    }

    @Override
    public synchronized boolean deleteById(String demandId) {
        if (demandId == null) return false;
        String sql = "DELETE FROM demand_records WHERE demand_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, demandId.trim());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete demand record: " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized int count() {
        String sql = "SELECT COUNT(*) FROM demand_records";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count demands: " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized int countByStatus(DemandStatus status) {
        if (status == null) return 0;
        String sql = "SELECT COUNT(*) FROM demand_records WHERE status = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count demands by status: " + e.getMessage(), e);
        }
    }

    private List<DemandRecord> queryList(String sql, String... params) {
        List<DemandRecord> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to execute demand query: " + e.getMessage(), e);
        }
        return list;
    }

    private DemandRecord mapRow(ResultSet rs) throws SQLException {
        return new DemandRecord(
                rs.getString("demand_id"),
                rs.getString("student_id"),
                rs.getString("item_id"),
                rs.getInt("requested_quantity"),
                LocalDate.parse(rs.getString("request_date")),
                DemandStatus.valueOf(rs.getString("status")),
                rs.getString("remarks")
        );
    }
}

