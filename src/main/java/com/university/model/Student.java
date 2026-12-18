package com.university.model;

import java.util.Objects;

/**
 * Abstract base domain model representing a university student.
 * Maps to the {@code students(id, name, email, type, thesis_topic)} table.
 * Design pattern: Product base class for the Factory pattern ({@link com.university.factory.StudentFactory}).
 */
public abstract class Student {

    private final String id;
    private String name;
    private String email;
    private final StudentType type;

    /**
     * Initializes common student fields with required-field validation.
     *
     * @param id    unique student identifier (non-blank)
     * @param name  student full name (non-blank)
     * @param email student email address (non-blank, valid basic format)
     * @param type  student category (non-null)
     */
    protected Student(String id, String name, String email, StudentType type) {
        this.id = requireNonBlank(id, "Student ID");
        this.name = requireNonBlank(name, "Student name");
        this.email = validateEmail(email);
        if (type == null) {
            throw new IllegalArgumentException("Student type must not be null.");
        }
        this.type = type;
    }

    /**
     * Returns the maximum credit hours this student may register for in a single term.
     *
     * @return maximum term credits
     */
    public abstract int getMaxCredits();

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = requireNonBlank(name, "Student name");
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = validateEmail(email);
    }

    private static String validateEmail(String email) {
        String trimmed = requireNonBlank(email, "Student email");
        int atIndex = trimmed.indexOf('@');
        if (atIndex <= 0 || atIndex == trimmed.length() - 1 || trimmed.contains(" ")) {
            throw new IllegalArgumentException("Invalid student email: " + email);
        }
        return trimmed;
    }

    public StudentType getType() {
        return type;
    }

    protected static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Student other)) {
            return false;
        }
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return String.format("%s[id=%s, name=%s, email=%s, type=%s, maxCredits=%d]",
                getClass().getSimpleName(), id, name, email, type, getMaxCredits());
    }
}
