package com.university.observer;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Immutable event emitted when a student successfully registers for a course.
 * Design pattern: Observer pattern (Event payload).
 *
 * @param studentId  ID of the registered student
 * @param courseCode code of the enrolled course
 * @param timestamp  event creation timestamp
 * @param message    human-readable event summary
 */
public record RegistrationEvent(
        String studentId,
        String courseCode,
        LocalDateTime timestamp,
        String message
) {
    public RegistrationEvent {
        Objects.requireNonNull(studentId, "Student ID must not be null.");
        Objects.requireNonNull(courseCode, "Course code must not be null.");
        Objects.requireNonNull(timestamp, "Timestamp must not be null.");
        Objects.requireNonNull(message, "Message must not be null.");
    }

    /**
     * Creates a {@link RegistrationEvent} stamped with the current time and a formatted summary.
     *
     * @param studentId  student ID
     * @param courseCode course code
     * @return immutable event instance
     */
    public static RegistrationEvent of(String studentId, String courseCode) {
        String summary = String.format("Course registered: student %s enrolled in %s", studentId, courseCode);
        return new RegistrationEvent(studentId, courseCode, LocalDateTime.now(), summary);
    }
}
