package com.university.factory;

import com.university.model.GraduateStudent;
import com.university.model.PartTimeStudent;
import com.university.model.Student;
import com.university.model.StudentType;
import com.university.model.UndergraduateStudent;

/**
 * Factory class responsible for instantiating concrete {@link Student} subclasses.
 * All code outside this factory must obtain student instances through these methods rather than calling {@code new}.
 * Design pattern: Factory pattern.
 */
public final class StudentFactory {

    private StudentFactory() {
        // Utility factory class; prevent instantiation.
    }

    /**
     * Creates a concrete {@link Student} instance for types that do not require a thesis topic
     * ({@link StudentType#UNDERGRADUATE} and {@link StudentType#PART_TIME}).
     *
     * @param type  student category (must not be null or {@link StudentType#GRADUATE})
     * @param id    unique student identifier
     * @param name  student full name
     * @param email student email address
     * @return concrete {@link Student} instance
     */
    public static Student createStudent(StudentType type, String id, String name, String email) {
        return createStudent(type, id, name, email, null);
    }

    /**
     * Creates a concrete {@link Student} instance based on {@link StudentType}.
     * {@code thesisTopic} is required for {@link StudentType#GRADUATE} and ignored for other types.
     *
     * @param type        student category (must not be null)
     * @param id          unique student identifier
     * @param name        student full name
     * @param email       student email address
     * @param thesisTopic thesis topic (required when {@code type == StudentType.GRADUATE})
     * @return concrete {@link Student} instance
     */
    public static Student createStudent(StudentType type, String id, String name, String email, String thesisTopic) {
        if (type == null) {
            throw new IllegalArgumentException("Student type must not be null.");
        }
        return switch (type) {
            case UNDERGRADUATE -> new UndergraduateStudent(id, name, email);
            case GRADUATE -> {
                if (thesisTopic == null || thesisTopic.isBlank()) {
                    throw new IllegalArgumentException("Thesis topic is required for graduate students.");
                }
                yield new GraduateStudent(id, name, email, thesisTopic);
            }
            case PART_TIME -> new PartTimeStudent(id, name, email);
        };
    }
}
