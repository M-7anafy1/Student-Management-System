package com.university.model;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Objects;

/**
 * Domain model representing a scheduled weekly time slot for a course.
 * Maps to the {@code time_slots(id, course_code, day, start_time, end_time)} table.
 * Design pattern: Domain model (none).
 */
public class TimeSlot {

    private int id;
    private final String courseCode;
    private final DayOfWeek day;
    private final LocalTime startTime;
    private final LocalTime endTime;

    /**
     * Creates an unsaved time slot with default {@code id = 0}.
     *
     * @param courseCode course code (non-blank)
     * @param day        day of week (non-null)
     * @param startTime  slot start time (non-null)
     * @param endTime    slot end time (non-null, strictly after {@code startTime})
     */
    public TimeSlot(String courseCode, DayOfWeek day, LocalTime startTime, LocalTime endTime) {
        this(0, courseCode, day, startTime, endTime);
    }

    /**
     * Creates a time slot with an explicit database ID ({@code 0} for unsaved slots).
     *
     * @param id         time slot identifier (>= 0)
     * @param courseCode course code (non-blank)
     * @param day        day of week (non-null)
     * @param startTime  slot start time (non-null)
     * @param endTime    slot end time (non-null, strictly after {@code startTime})
     */
    public TimeSlot(int id, String courseCode, DayOfWeek day, LocalTime startTime, LocalTime endTime) {
        this.id = validateId(id);
        if (courseCode == null || courseCode.isBlank()) {
            throw new IllegalArgumentException("Course code must not be blank.");
        }
        if (day == null) {
            throw new IllegalArgumentException("Day of week must not be null.");
        }
        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException("Start time and end time must not be null.");
        }
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException(
                    "End time (" + endTime + ") must be strictly after start time (" + startTime + ").");
        }
        this.courseCode = courseCode.trim();
        this.day = day;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    /**
     * Checks whether this time slot conflicts with another slot (same day and overlapping intervals).
     * Adjacent slots (e.g., 09:00-10:00 and 10:00-11:00) do not overlap.
     *
     * @param other another time slot to compare against
     * @return {@code true} if both slots are on the same day and overlap in time
     */
    public boolean overlapsWith(TimeSlot other) {
        if (other == null || this.day != other.day) {
            return false;
        }
        return this.startTime.isBefore(other.endTime) && other.startTime.isBefore(this.endTime);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = validateId(id);
    }

    private static int validateId(int id) {
        if (id < 0) {
            throw new IllegalArgumentException("TimeSlot ID must not be negative.");
        }
        return id;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public DayOfWeek getDay() {
        return day;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TimeSlot other)) {
            return false;
        }
        return id == other.id
                && Objects.equals(courseCode, other.courseCode)
                && day == other.day
                && Objects.equals(startTime, other.startTime)
                && Objects.equals(endTime, other.endTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, courseCode, day, startTime, endTime);
    }

    @Override
    public String toString() {
        return String.format("TimeSlot[id=%d, courseCode=%s, day=%s, %s-%s]",
                id, courseCode, day, startTime, endTime);
    }
}
