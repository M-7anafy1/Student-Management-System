package com.university.repository;

import com.university.database.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Provides JDBC persistence operations for student-course enrollments in the {@code enrollments} table.
 * Design pattern: None (persistence layer, not one of the 5 required design patterns).
 */
public class EnrollmentRepository {

    /**
     * Immutable representation of a persisted enrollment pair.
     *
     * @param studentId  enrolled student ID
     * @param courseCode enrolled course code
     */
    public record Enrollment(String studentId, String courseCode) {
    }

    public void enroll(String studentId, String courseCode) {
        Objects.requireNonNull(studentId, "Student ID must not be null.");
        Objects.requireNonNull(courseCode, "Course code must not be null.");
        String sql = "INSERT INTO enrollments (student_id, course_code) VALUES (?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, studentId);
            stmt.setString(2, courseCode);
            stmt.executeUpdate();
        } catch (SQLException ex) {
            throw new RuntimeException(
                    "Failed to enroll student " + studentId + " in course " + courseCode, ex);
        }
    }

    public boolean drop(String studentId, String courseCode) {
        Objects.requireNonNull(studentId, "Student ID must not be null.");
        Objects.requireNonNull(courseCode, "Course code must not be null.");
        String sql = "DELETE FROM enrollments WHERE student_id = ? AND course_code = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, studentId);
            stmt.setString(2, courseCode);
            return stmt.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RuntimeException(
                    "Failed to drop student " + studentId + " from course " + courseCode, ex);
        }
    }

    public boolean isEnrolled(String studentId, String courseCode) {
        Objects.requireNonNull(studentId, "Student ID must not be null.");
        Objects.requireNonNull(courseCode, "Course code must not be null.");
        String sql = "SELECT 1 FROM enrollments WHERE student_id = ? AND course_code = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, studentId);
            stmt.setString(2, courseCode);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new RuntimeException(
                    "Failed to check enrollment for student " + studentId + " in course " + courseCode, ex);
        }
    }

    public List<String> findCourseCodesByStudent(String studentId) {
        Objects.requireNonNull(studentId, "Student ID must not be null.");
        String sql = "SELECT course_code FROM enrollments WHERE student_id = ? ORDER BY course_code";
        List<String> courseCodes = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    courseCodes.add(rs.getString("course_code"));
                }
            }
            return courseCodes;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to find courses for student: " + studentId, ex);
        }
    }

    public List<String> findStudentIdsByCourse(String courseCode) {
        Objects.requireNonNull(courseCode, "Course code must not be null.");
        String sql = "SELECT student_id FROM enrollments WHERE course_code = ? ORDER BY student_id";
        List<String> studentIds = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, courseCode);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    studentIds.add(rs.getString("student_id"));
                }
            }
            return studentIds;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to find students for course: " + courseCode, ex);
        }
    }

    public int countByCourse(String courseCode) {
        Objects.requireNonNull(courseCode, "Course code must not be null.");
        String sql = "SELECT COUNT(*) FROM enrollments WHERE course_code = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, courseCode);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to count enrollments for course: " + courseCode, ex);
        }
    }

    public List<Enrollment> findAll() {
        String sql = "SELECT student_id, course_code FROM enrollments ORDER BY student_id, course_code";
        List<Enrollment> enrollments = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                enrollments.add(new Enrollment(rs.getString("student_id"), rs.getString("course_code")));
            }
            return enrollments;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to list all enrollments.", ex);
        }
    }
}
