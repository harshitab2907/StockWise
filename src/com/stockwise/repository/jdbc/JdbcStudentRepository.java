package com.stockwise.repository.jdbc;

import com.stockwise.exception.DatabaseException;
import com.stockwise.model.Student;
import com.stockwise.repository.StudentRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of StudentRepository using PreparedStatement and ResultSet mapping.
 * Assigned to: Janvi / Sidak
 */
public class JdbcStudentRepository implements StudentRepository {

    private final DatabaseManager dbManager;

    public JdbcStudentRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    @Override
    public synchronized Student save(Student student) {
        if (student == null) {
            throw new IllegalArgumentException("Cannot save null student.");
        }
        if (existsById(student.getStudentId())) {
            String sql = "UPDATE students SET student_name = ?, roll_number = ?, department = ?, " +
                    "email = ?, phone_number = ? WHERE student_id = ?";
            try (Connection conn = dbManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, student.getStudentName());
                ps.setString(2, student.getRollNumber());
                ps.setString(3, student.getDepartment());
                ps.setString(4, student.getEmail());
                ps.setString(5, student.getPhoneNumber());
                ps.setString(6, student.getStudentId());
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new DatabaseException("Failed to update student via JDBC: " + e.getMessage(), e);
            }
        } else {
            String sql = "INSERT INTO students (student_id, student_name, roll_number, department, email, phone_number) " +
                    "VALUES (?, ?, ?, ?, ?, ?)";
            try (Connection conn = dbManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, student.getStudentId());
                ps.setString(2, student.getStudentName());
                ps.setString(3, student.getRollNumber());
                ps.setString(4, student.getDepartment());
                ps.setString(5, student.getEmail());
                ps.setString(6, student.getPhoneNumber());
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new DatabaseException("Failed to insert student via JDBC: " + e.getMessage(), e);
            }
        }
        return student;
    }

    @Override
    public synchronized Optional<Student> findById(String studentId) {
        if (studentId == null) return Optional.empty();
        String sql = "SELECT * FROM students WHERE student_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find student by ID: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public synchronized Optional<Student> findByRollNumber(String rollNumber) {
        if (rollNumber == null) return Optional.empty();
        String sql = "SELECT * FROM students WHERE LOWER(roll_number) = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rollNumber.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find student by roll number: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public synchronized List<Student> findAll() {
        String sql = "SELECT * FROM students ORDER BY student_id ASC";
        List<Student> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to list students: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public synchronized List<Student> findByNameContaining(String name) {
        if (name == null || name.trim().isEmpty()) return Collections.emptyList();
        String sql = "SELECT * FROM students WHERE LOWER(student_name) LIKE ?";
        List<Student> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + name.trim().toLowerCase() + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to search students by name: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public synchronized boolean deleteById(String studentId) {
        if (studentId == null) return false;
        String sql = "DELETE FROM students WHERE student_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId.trim());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete student: " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized boolean existsById(String studentId) {
        if (studentId == null) return false;
        String sql = "SELECT 1 FROM students WHERE student_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to check student existence: " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized boolean existsByRollNumber(String rollNumber) {
        return findByRollNumber(rollNumber).isPresent();
    }

    @Override
    public synchronized int count() {
        String sql = "SELECT COUNT(*) FROM students";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count students: " + e.getMessage(), e);
        }
    }

    private Student mapRow(ResultSet rs) throws SQLException {
        return new Student(
                rs.getString("student_id"),
                rs.getString("student_name"),
                rs.getString("roll_number"),
                rs.getString("department"),
                rs.getString("email"),
                rs.getString("phone_number")
        );
    }
}

