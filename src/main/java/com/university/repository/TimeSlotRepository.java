package com.university.repository;

import com.university.database.DatabaseManager;
import com.university.model.TimeSlot;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Provides JDBC persistence operations for {@link TimeSlot} records in the {@code time_slots} table.
 * Stores days using {@link DayOfWeek#name()} and times in ISO {@code HH:mm} format.
 * Design pattern: None (persistence layer, not one of the 5 required design patterns).
 */
public class TimeSlotRepository {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    public TimeSlot save(TimeSlot slot) {
        Objects.requireNonNull(slot, "TimeSlot must not be null.");
        String sql = "INSERT INTO time_slots (course_code, day, start_time, end_time) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, slot.getCourseCode());
            stmt.setString(2, slot.getDay().name());
            stmt.setString(3, slot.getStartTime().format(TIME_FORMATTER));
            stmt.setString(4, slot.getEndTime().format(TIME_FORMATTER));
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    slot.setId(keys.getInt(1));
                }
            }
            return slot;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to save time slot for course: " + slot.getCourseCode(), ex);
        }
    }

    public Optional<TimeSlot> findById(int id) {
        String sql = "SELECT id, course_code, day, start_time, end_time FROM time_slots WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to find time slot with ID: " + id, ex);
        }
    }

    public List<TimeSlot> findByCourse(String courseCode) {
        Objects.requireNonNull(courseCode, "Course code must not be null.");
        String sql = "SELECT id, course_code, day, start_time, end_time FROM time_slots WHERE course_code = ? ORDER BY id";
        List<TimeSlot> slots = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, courseCode);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    slots.add(mapRow(rs));
                }
            }
            return slots;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to find time slots for course: " + courseCode, ex);
        }
    }

    public List<TimeSlot> findAll() {
        String sql = "SELECT id, course_code, day, start_time, end_time FROM time_slots ORDER BY id";
        List<TimeSlot> slots = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                slots.add(mapRow(rs));
            }
            return slots;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to list all time slots.", ex);
        }
    }

    public boolean deleteById(int id) {
        String sql = "DELETE FROM time_slots WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to delete time slot with ID: " + id, ex);
        }
    }

    public int deleteByCourse(String courseCode) {
        Objects.requireNonNull(courseCode, "Course code must not be null.");
        String sql = "DELETE FROM time_slots WHERE course_code = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, courseCode);
            return stmt.executeUpdate();
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to delete time slots for course: " + courseCode, ex);
        }
    }

    private static TimeSlot mapRow(ResultSet rs) throws SQLException {
        return new TimeSlot(
                rs.getInt("id"),
                rs.getString("course_code"),
                DayOfWeek.valueOf(rs.getString("day")),
                LocalTime.parse(rs.getString("start_time"), TIME_FORMATTER),
                LocalTime.parse(rs.getString("end_time"), TIME_FORMATTER)
        );
    }
}
