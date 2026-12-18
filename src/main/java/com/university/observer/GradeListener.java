package com.university.observer;

/**
 * Listener interface for observing academic events including grade changes, course registrations, and course drops.
 * Design pattern: Observer pattern (Observer interface).
 */
public interface GradeListener {

    /**
     * Invoked when a student's grade is recorded or updated.
     *
     * @param event grade change details
     */
    void onGradeChanged(GradeChangedEvent event);

    /**
     * Invoked when a student successfully registers for a course.
     *
     * @param event registration details
     */
    void onCourseRegistered(RegistrationEvent event);

    /**
     * Invoked when a student drops an enrolled course.
     *
     * @param event drop details
     */
    void onCourseDropped(CourseDroppedEvent event);
}
