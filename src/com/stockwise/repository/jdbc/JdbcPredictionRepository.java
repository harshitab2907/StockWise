package com.stockwise.repository.jdbc;

import com.stockwise.exception.DatabaseException;
import com.stockwise.model.Prediction;
import com.stockwise.model.Prediction.MonthConsumption;
import com.stockwise.model.PredictionStatus;
import com.stockwise.repository.PredictionRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of PredictionRepository.
 * Assigned to: Janvi / Harshita
 */
public class JdbcPredictionRepository implements PredictionRepository {

    private final DatabaseManager dbManager;

    public JdbcPredictionRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    @Override
    public synchronized Prediction save(Prediction prediction) {
        if (prediction == null) {
            throw new IllegalArgumentException("Cannot save null prediction.");
        }
        String serializedMonths = serializeMonths(prediction.getReferenceMonths());
        if (findById(prediction.getPredictionId()).isPresent()) {
            String sql = "UPDATE predictions SET item_id = ?, target_year_month = ?, predicted_demand = ?, " +
                    "actual_demand = ?, suggested_restock_quantity = ?, prediction_date = ?, status = ?, " +
                    "high_demand = ?, reference_months_data = ?, explanation = ? WHERE prediction_id = ?";
            try (Connection conn = dbManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, prediction.getItemId());
                ps.setString(2, prediction.getTargetYearMonth().toString());
                ps.setDouble(3, prediction.getPredictedDemand());
                if (prediction.getActualDemand() != null) {
                    ps.setInt(4, prediction.getActualDemand());
                } else {
                    ps.setNull(4, Types.INTEGER);
                }
                ps.setInt(5, prediction.getSuggestedRestockQuantity());
                ps.setString(6, prediction.getPredictionDate().toString());
                ps.setString(7, prediction.getStatus().name());
                ps.setInt(8, prediction.isHighDemand() ? 1 : 0);
                ps.setString(9, serializedMonths);
                ps.setString(10, prediction.getExplanation());
                ps.setString(11, prediction.getPredictionId());
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new DatabaseException("Failed to update prediction: " + e.getMessage(), e);
            }
        } else {
            String sql = "INSERT INTO predictions (prediction_id, item_id, target_year_month, predicted_demand, " +
                    "actual_demand, suggested_restock_quantity, prediction_date, status, high_demand, " +
                    "reference_months_data, explanation) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = dbManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, prediction.getPredictionId());
                ps.setString(2, prediction.getItemId());
                ps.setString(3, prediction.getTargetYearMonth().toString());
                ps.setDouble(4, prediction.getPredictedDemand());
                if (prediction.getActualDemand() != null) {
                    ps.setInt(5, prediction.getActualDemand());
                } else {
                    ps.setNull(5, Types.INTEGER);
                }
                ps.setInt(6, prediction.getSuggestedRestockQuantity());
                ps.setString(7, prediction.getPredictionDate().toString());
                ps.setString(8, prediction.getStatus().name());
                ps.setInt(9, prediction.isHighDemand() ? 1 : 0);
                ps.setString(10, serializedMonths);
                ps.setString(11, prediction.getExplanation());
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new DatabaseException("Failed to insert prediction: " + e.getMessage(), e);
            }
        }
        return prediction;
    }

    @Override
    public synchronized Optional<Prediction> findById(String predictionId) {
        if (predictionId == null) return Optional.empty();
        String sql = "SELECT * FROM predictions WHERE prediction_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, predictionId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query prediction: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public synchronized List<Prediction> findAll() {
        String sql = "SELECT * FROM predictions ORDER BY prediction_date DESC, prediction_id DESC";
        List<Prediction> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to list predictions: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public synchronized List<Prediction> findByItemId(String itemId) {
        if (itemId == null) return Collections.emptyList();
        String sql = "SELECT * FROM predictions WHERE LOWER(item_id) = ? ORDER BY prediction_date DESC, prediction_id DESC";
        List<Prediction> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemId.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch predictions for item: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public synchronized Optional<Prediction> findLatestByItemId(String itemId) {
        if (itemId == null) return Optional.empty();
        String sql = "SELECT * FROM predictions WHERE LOWER(item_id) = ? ORDER BY prediction_date DESC, prediction_id DESC LIMIT 1";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemId.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch latest prediction: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public synchronized int count() {
        String sql = "SELECT COUNT(*) FROM predictions";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count predictions: " + e.getMessage(), e);
        }
    }

    private Prediction mapRow(ResultSet rs) throws SQLException {
        List<MonthConsumption> months = deserializeMonths(rs.getString("reference_months_data"));
        Prediction pred = new Prediction(
                rs.getString("prediction_id"),
                rs.getString("item_id"),
                YearMonth.parse(rs.getString("target_year_month")),
                rs.getDouble("predicted_demand"),
                rs.getInt("suggested_restock_quantity"),
                PredictionStatus.valueOf(rs.getString("status")),
                rs.getInt("high_demand") == 1,
                months,
                rs.getString("explanation")
        );
        int actualVal = rs.getInt("actual_demand");
        if (!rs.wasNull()) {
            pred.setActualDemand(actualVal);
        }
        String predDate = rs.getString("prediction_date");
        if (predDate != null && !predDate.isEmpty()) {
            pred.setPredictionDate(LocalDate.parse(predDate));
        }
        return pred;
    }

    private String serializeMonths(List<MonthConsumption> months) {
        if (months == null || months.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < months.size(); i++) {
            MonthConsumption mc = months.get(i);
            if (i > 0) sb.append(";;");
            String safeDesc = (mc.getSourceDescription() == null ? "" : mc.getSourceDescription())
                    .replace("|", "/").replace(";;", ";");
            sb.append(mc.getYearMonth().toString())
                    .append('|').append(mc.getConsumedQuantity())
                    .append('|').append(mc.isCovered())
                    .append('|').append(safeDesc);
        }
        return sb.toString();
    }

    private List<MonthConsumption> deserializeMonths(String data) {
        List<MonthConsumption> list = new ArrayList<>();
        if (data == null || data.trim().isEmpty()) return list;
        for (String entry : data.split(";;")) {
            String[] parts = entry.split("\\|", 4);
            if (parts.length == 4) {
                list.add(new MonthConsumption(
                        YearMonth.parse(parts[0]),
                        Integer.parseInt(parts[1]),
                        Boolean.parseBoolean(parts[2]),
                        parts[3]
                ));
            }
        }
        return list;
    }
}

