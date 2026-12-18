package com.university.model;

/**
 * Represents a mandatory core curriculum course.
 * Design pattern: Concrete product for the Factory pattern ({@link com.university.factory.CourseFactory}).
 */
public class CoreCourse extends Course {

    /**
     * Creates a core course.
     * <p>Note: Do not invoke directly outside {@link com.university.factory.CourseFactory}.</p>
     *
     * @param code        unique course code
     * @param title       course title
     * @param creditHours credit hours (> 0)
     * @param capacity    enrollment capacity (> 0)
     */
    public CoreCourse(String code, String title, int creditHours, int capacity) {
        super(code, title, creditHours, capacity, CourseType.CORE);
    }
}
