package com.university.observer;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Thread-safe publisher that manages {@link GradeListener} subscriptions and dispatches
 * grade, registration, and course drop events.
 * Design pattern: Observer pattern (Subject / Publisher).
 */
public class AcademicEventPublisher {

    private final CopyOnWriteArrayList<GradeListener> listeners = new CopyOnWriteArrayList<>();

    public void addListener(GradeListener listener) {
        Objects.requireNonNull(listener, "Listener must not be null.");
        listeners.addIfAbsent(listener);
    }

    public void removeListener(GradeListener listener) {
        if (listener != null) {
            listeners.remove(listener);
        }
    }

    public void clearListeners() {
        listeners.clear();
    }

    public int getListenerCount() {
        return listeners.size();
    }

    public void notifyGradeChanged(GradeChangedEvent event) {
        Objects.requireNonNull(event, "GradeChangedEvent must not be null.");
        for (GradeListener listener : listeners) {
            listener.onGradeChanged(event);
        }
    }

    public void notifyCourseRegistered(RegistrationEvent event) {
        Objects.requireNonNull(event, "RegistrationEvent must not be null.");
        for (GradeListener listener : listeners) {
            listener.onCourseRegistered(event);
        }
    }

    public void notifyCourseDropped(CourseDroppedEvent event) {
        Objects.requireNonNull(event, "CourseDroppedEvent must not be null.");
        for (GradeListener listener : listeners) {
            listener.onCourseDropped(event);
        }
    }
}
