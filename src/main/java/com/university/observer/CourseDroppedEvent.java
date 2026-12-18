package com.university.observer;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Immutable event emitted when a student drops a previously enrolled course.
 * Design pattern: Observer pattern (Event payload).
 *
 * @param studentId  ID of the student dropping the course
 * @param courseCode code of the dropped course
 * @param timestamp  event creation timestamp
 * @param message    human-readable event summary
 */
public record CourseDroppedEvent(
        String studentId,
        String courseCode,
        LocalDateTime timestamp,
        String message
) {
    public CourseDroppedEvent {
        Objects.requireNonNull(studentId, "Student ID must not be null.");
        Objects.requireNonNull(courseCode, "Course code must not be null.");
        Objects.requireNonNull(timestamp, "Timestamp must not be null.");
        Objects.requireNonNull(message, "Message must not be null.");
    }

    /**
     * Creates a {@link CourseDroppedEvent} stamped with the current time and a formatted summary.
     *
     * @param studentId  student ID
     * @param courseCode course code
     * @return immutable event instance
     */
    public static CourseDroppedEvent of(String studentId, String courseCode) {
        String summary = String.format("Course dropped: student %s dropped %s", studentId, courseCode);
        return new CourseDroppedEvent(studentId, courseCode, LocalDateTime.now(), summary);
    }
}
