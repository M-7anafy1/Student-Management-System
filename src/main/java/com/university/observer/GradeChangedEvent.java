package com.university.observer;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Immutable event emitted when a student's grade is recorded or updated.
 * Design pattern: Observer pattern (Event payload).
 *
 * @param studentId    ID of the student whose grade changed
 * @param courseCode   code of the graded course
 * @param finalScore   computed final numerical score
 * @param gradeLabel   computed letter grade or Pass/Fail label
 * @param strategyName name of the grading strategy applied
 * @param timestamp    event creation timestamp
 * @param message      human-readable event summary
 */
public record GradeChangedEvent(
        String studentId,
        String courseCode,
        double finalScore,
        String gradeLabel,
        String strategyName,
        LocalDateTime timestamp,
        String message
) {
    public GradeChangedEvent {
        Objects.requireNonNull(studentId, "Student ID must not be null.");
        Objects.requireNonNull(courseCode, "Course code must not be null.");
        Objects.requireNonNull(gradeLabel, "Grade label must not be null.");
        Objects.requireNonNull(strategyName, "Strategy name must not be null.");
        Objects.requireNonNull(timestamp, "Timestamp must not be null.");
        Objects.requireNonNull(message, "Message must not be null.");
    }

    /**
     * Creates a {@link GradeChangedEvent} stamped with the current time and a formatted summary.
     *
     * @param studentId    student ID
     * @param courseCode   course code
     * @param finalScore   computed final score
     * @param gradeLabel   computed grade label
     * @param strategyName strategy name used
     * @return immutable event instance
     */
    public static GradeChangedEvent of(String studentId, String courseCode,
                                       double finalScore, String gradeLabel, String strategyName) {
        String summary = String.format(
                "Grade updated: student %s in %s -> %.2f (%s) [%s]",
                studentId, courseCode, finalScore, gradeLabel, strategyName);
        return new GradeChangedEvent(studentId, courseCode, finalScore, gradeLabel,
                strategyName, LocalDateTime.now(), summary);
    }
}
