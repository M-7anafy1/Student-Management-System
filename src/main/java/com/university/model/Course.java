package com.university.model;

import java.util.Objects;

/**
 * Abstract base domain model representing a university course.
 * Maps to the {@code courses(code, title, credit_hours, capacity, type, lab_hours)} table.
 * Design pattern: Product base class for the Factory pattern ({@link com.university.factory.CourseFactory}).
 */
public abstract class Course {

    private final String code;
    private String title;
    private int creditHours;
    private int capacity;
    private final CourseType type;

    /**
     * Initializes common course fields with required-field and positive-number validation.
     *
     * @param code        unique course code (non-blank)
     * @param title       course title (non-blank)
     * @param creditHours course credit hours (must be > 0)
     * @param capacity    maximum enrolled students (must be > 0)
     * @param type        course category (non-null)
     */
    protected Course(String code, String title, int creditHours, int capacity, CourseType type) {
        this.code = requireNonBlank(code, "Course code");
        this.title = requireNonBlank(title, "Course title");
        this.creditHours = requirePositive(creditHours, "Credit hours");
        this.capacity = requirePositive(capacity, "Course capacity");
        if (type == null) {
            throw new IllegalArgumentException("Course type must not be null.");
        }
        this.type = type;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = requireNonBlank(title, "Course title");
    }

    public int getCreditHours() {
        return creditHours;
    }

    public void setCreditHours(int creditHours) {
        this.creditHours = requirePositive(creditHours, "Credit hours");
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = requirePositive(capacity, "Course capacity");
    }

    public CourseType getType() {
        return type;
    }

    protected static int requirePositive(int value, String fieldName) {
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than 0.");
        }
        return value;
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
        if (!(o instanceof Course other)) {
            return false;
        }
        return Objects.equals(code, other.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code);
    }

    @Override
    public String toString() {
        return String.format("%s[code=%s, title=%s, creditHours=%d, capacity=%d, type=%s]",
                getClass().getSimpleName(), code, title, creditHours, capacity, type);
    }
}
