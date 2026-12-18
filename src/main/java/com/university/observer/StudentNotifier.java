package com.university.observer;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Concrete listener that formats human-readable timestamped notifications for grade changes,
 * registrations, and course drops, keeping a thread-safe in-memory log for the Dashboard and demos.
 * Design pattern: Observer pattern (Concrete Observer).
 */
public class StudentNotifier implements GradeListener {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final CopyOnWriteArrayList<String> notifications = new CopyOnWriteArrayList<>();
    private volatile boolean consoleOutput;

    /**
     * Creates a notifier with console printing disabled by default.
     */
    public StudentNotifier() {
        this(false);
    }

    /**
     * Creates a notifier with configurable console printing.
     *
     * @param consoleOutput {@code true} to also print each formatted notification to {@code System.out}
     */
    public StudentNotifier(boolean consoleOutput) {
        this.consoleOutput = consoleOutput;
    }

    @Override
    public void onGradeChanged(GradeChangedEvent event) {
        record(event.timestamp(), event.message());
    }

    @Override
    public void onCourseRegistered(RegistrationEvent event) {
        record(event.timestamp(), event.message());
    }

    @Override
    public void onCourseDropped(CourseDroppedEvent event) {
        record(event.timestamp(), event.message());
    }

    /**
     * Returns an unmodifiable snapshot of all recorded notifications in chronological order.
     *
     * @return immutable list of formatted notification strings
     */
    public List<String> getNotifications() {
        return List.copyOf(notifications);
    }

    /**
     * Clears all stored notification entries.
     */
    public void clearNotifications() {
        notifications.clear();
    }

    public boolean isConsoleOutput() {
        return consoleOutput;
    }

    public void setConsoleOutput(boolean consoleOutput) {
        this.consoleOutput = consoleOutput;
    }

    private void record(LocalDateTime timestamp, String message) {
        String entry = "[" + timestamp.format(TIME_FORMAT) + "] " + message;
        notifications.add(entry);
        if (consoleOutput) {
            System.out.println("[Notification] " + entry);
        }
    }
}
