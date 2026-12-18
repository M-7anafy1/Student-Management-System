package com.university.repository;

import com.university.database.DatabaseManager;
import com.university.model.Grade;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Provides JDBC persistence operations for {@link Grade} records in the {@code grades} table.
 * Design pattern: None (persistence layer, not one of the 5 required design patterns).
 */
public class GradeRepository {

    public void saveOrUpdate(Grade grade) {
        Objects.requireNonNull(grade, "Grade must not be null.");
        String sql = """
                INSERT INTO grades (student_id, course_code, assignments, midterm, final_exam)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(student_id, course_code) DO UPDATE SET
                    assignments = excluded.assignments,
                    midterm = excluded.midterm,
                    final_exam = excluded.final_exam
                """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, grade.getStudentId());
            stmt.setString(2, grade.getCourseCode());
            stmt.setDouble(3, grade.getAssignments());
            stmt.setDouble(4, grade.getMidterm());
            stmt.setDouble(5, grade.getFinalExam());
            stmt.executeUpdate();
        } catch (SQLException ex) {
            throw new RuntimeException(
                    "Failed to save or update grade for student " + grade.getStudentId()
                            + " in course " + grade.getCourseCode(), ex);
        }
    }

    public Optional<Grade> findByStudentAndCourse(String studentId, String courseCode) {
        Objects.requireNonNull(studentId, "Student ID must not be null.");
        Objects.requireNonNull(courseCode, "Course code must not be null.");
        String sql = """
                SELECT student_id, course_code, assignments, midterm, final_exam
                FROM grades WHERE student_id = ? AND course_code = ?
                """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, studentId);
            stmt.setString(2, courseCode);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new RuntimeException(
                    "Failed to find grade for student " + studentId + " in course " + courseCode, ex);
        }
    }

    public List<Grade> findByStudent(String studentId) {
        Objects.requireNonNull(studentId, "Student ID must not be null.");
        String sql = """
                SELECT student_id, course_code, assignments, midterm, final_exam
                FROM grades WHERE student_id = ? ORDER BY course_code
                """;
        List<Grade> grades = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    grades.add(mapRow(rs));
                }
            }
            return grades;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to find grades for student: " + studentId, ex);
        }
    }

    public List<Grade> findByCourse(String courseCode) {
        Objects.requireNonNull(courseCode, "Course code must not be null.");
        String sql = """
                SELECT student_id, course_code, assignments, midterm, final_exam
                FROM grades WHERE course_code = ? ORDER BY student_id
                """;
        List<Grade> grades = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, courseCode);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    grades.add(mapRow(rs));
                }
            }
            return grades;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to find grades for course: " + courseCode, ex);
        }
    }

    public boolean delete(String studentId, String courseCode) {
        Objects.requireNonNull(studentId, "Student ID must not be null.");
        Objects.requireNonNull(courseCode, "Course code must not be null.");
        String sql = "DELETE FROM grades WHERE student_id = ? AND course_code = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, studentId);
            stmt.setString(2, courseCode);
            return stmt.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RuntimeException(
                    "Failed to delete grade for student " + studentId + " in course " + courseCode, ex);
        }
    }

    public List<Grade> findAll() {
        String sql = """
                SELECT student_id, course_code, assignments, midterm, final_exam
                FROM grades ORDER BY student_id, course_code
                """;
        List<Grade> grades = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                grades.add(mapRow(rs));
            }
            return grades;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to list all grades.", ex);
        }
    }

    private static Grade mapRow(ResultSet rs) throws SQLException {
        return new Grade(
                rs.getString("student_id"),
                rs.getString("course_code"),
                rs.getDouble("assignments"),
                rs.getDouble("midterm"),
                rs.getDouble("final_exam")
        );
    }
}
