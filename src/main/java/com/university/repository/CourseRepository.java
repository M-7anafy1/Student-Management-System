package com.university.repository;

import com.university.database.DatabaseManager;
import com.university.factory.CourseFactory;
import com.university.model.Course;
import com.university.model.CourseType;
import com.university.model.LabCourse;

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
 * Provides JDBC CRUD persistence operations for {@link Course} records in the {@code courses} table.
 * Reconstructs all course objects exclusively through {@link CourseFactory}.
 * Design pattern: None (persistence layer, not one of the 5 required design patterns).
 */
public class CourseRepository {

    public void save(Course course) {
        Objects.requireNonNull(course, "Course must not be null.");
        String sql = "INSERT INTO courses (code, title, credit_hours, capacity, type, lab_hours) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, course.getCode());
            stmt.setString(2, course.getTitle());
            stmt.setInt(3, course.getCreditHours());
            stmt.setInt(4, course.getCapacity());
            stmt.setString(5, course.getType().name());
            bindLabHours(stmt, 6, course);
            stmt.executeUpdate();
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to save course with code: " + course.getCode(), ex);
        }
    }

    public boolean update(Course course) {
        Objects.requireNonNull(course, "Course must not be null.");
        String sql = "UPDATE courses SET title = ?, credit_hours = ?, capacity = ?, type = ?, lab_hours = ? WHERE code = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, course.getTitle());
            stmt.setInt(2, course.getCreditHours());
            stmt.setInt(3, course.getCapacity());
            stmt.setString(4, course.getType().name());
            bindLabHours(stmt, 5, course);
            stmt.setString(6, course.getCode());
            return stmt.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to update course with code: " + course.getCode(), ex);
        }
    }

    public boolean deleteById(String code) {
        Objects.requireNonNull(code, "Course code must not be null.");
        String sql = "DELETE FROM courses WHERE code = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, code);
            return stmt.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to delete course with code: " + code, ex);
        }
    }

    public Optional<Course> findByCode(String code) {
        Objects.requireNonNull(code, "Course code must not be null.");
        String sql = "SELECT code, title, credit_hours, capacity, type, lab_hours FROM courses WHERE code = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, code);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to find course with code: " + code, ex);
        }
    }

    public List<Course> findAll() {
        String sql = "SELECT code, title, credit_hours, capacity, type, lab_hours FROM courses ORDER BY code";
        List<Course> courses = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                courses.add(mapRow(rs));
            }
            return courses;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to list all courses.", ex);
        }
    }

    public boolean existsByCode(String code) {
        Objects.requireNonNull(code, "Course code must not be null.");
        String sql = "SELECT 1 FROM courses WHERE code = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, code);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to check existence of course code: " + code, ex);
        }
    }

    public int count() {
        String sql = "SELECT COUNT(*) FROM courses";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to count courses.", ex);
        }
    }

    private static void bindLabHours(PreparedStatement stmt, int paramIndex, Course course) throws SQLException {
        if (course instanceof LabCourse lab) {
            stmt.setInt(paramIndex, lab.getLabHours());
        } else {
            stmt.setNull(paramIndex, Types.INTEGER);
        }
    }

    private static Course mapRow(ResultSet rs) throws SQLException {
        CourseType type = CourseType.valueOf(rs.getString("type"));
        return CourseFactory.createCourse(
                type,
                rs.getString("code"),
                rs.getString("title"),
                rs.getInt("credit_hours"),
                rs.getInt("capacity"),
                rs.getInt("lab_hours")
        );
    }
}
