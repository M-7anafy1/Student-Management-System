package com.university.repository;

import com.university.database.DatabaseManager;
import com.university.factory.StudentFactory;
import com.university.model.GraduateStudent;
import com.university.model.Student;
import com.university.model.StudentType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Provides JDBC CRUD persistence operations for {@link Student} records in the {@code students} table.
 * Reconstructs all student objects exclusively through {@link StudentFactory}.
 * Design pattern: None (persistence layer, not one of the 5 required design patterns).
 */
public class StudentRepository {

    public void save(Student student) {
        Objects.requireNonNull(student, "Student must not be null.");
        String sql = "INSERT INTO students (id, name, email, type, thesis_topic) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, student.getId());
            stmt.setString(2, student.getName());
            stmt.setString(3, student.getEmail());
            stmt.setString(4, student.getType().name());
            bindThesisTopic(stmt, 5, student);
            stmt.executeUpdate();
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to save student with ID: " + student.getId(), ex);
        }
    }

    public boolean update(Student student) {
        Objects.requireNonNull(student, "Student must not be null.");
        String sql = "UPDATE students SET name = ?, email = ?, type = ?, thesis_topic = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, student.getName());
            stmt.setString(2, student.getEmail());
            stmt.setString(3, student.getType().name());
            bindThesisTopic(stmt, 4, student);
            stmt.setString(5, student.getId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to update student with ID: " + student.getId(), ex);
        }
    }

    public boolean deleteById(String id) {
        Objects.requireNonNull(id, "Student ID must not be null.");
        String sql = "DELETE FROM students WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to delete student with ID: " + id, ex);
        }
    }

    public Optional<Student> findById(String id) {
        Objects.requireNonNull(id, "Student ID must not be null.");
        String sql = "SELECT id, name, email, type, thesis_topic FROM students WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to find student with ID: " + id, ex);
        }
    }

    public List<Student> findAll() {
        String sql = "SELECT id, name, email, type, thesis_topic FROM students ORDER BY id";
        List<Student> students = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                students.add(mapRow(rs));
            }
            return students;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to list all students.", ex);
        }
    }

    public boolean existsById(String id) {
        Objects.requireNonNull(id, "Student ID must not be null.");
        String sql = "SELECT 1 FROM students WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to check existence of student ID: " + id, ex);
        }
    }

    public int count() {
        String sql = "SELECT COUNT(*) FROM students";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to count students.", ex);
        }
    }

    private static void bindThesisTopic(PreparedStatement stmt, int paramIndex, Student student) throws SQLException {
        if (student instanceof GraduateStudent graduate) {
            stmt.setString(paramIndex, graduate.getThesisTopic());
        } else {
            stmt.setNull(paramIndex, Types.VARCHAR);
        }
    }

    private static Student mapRow(ResultSet rs) throws SQLException {
        StudentType type = StudentType.valueOf(rs.getString("type"));
        return StudentFactory.createStudent(
                type,
                rs.getString("id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("thesis_topic")
        );
    }
}
