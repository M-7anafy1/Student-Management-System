package com.university.factory;

import com.university.model.CoreCourse;
import com.university.model.Course;
import com.university.model.CourseType;
import com.university.model.ElectiveCourse;
import com.university.model.LabCourse;

/**
 * Factory class responsible for instantiating concrete {@link Course} subclasses.
 * All code outside this factory must obtain course instances through these methods rather than calling {@code new}.
 * Design pattern: Factory pattern.
 */
public final class CourseFactory {

    private CourseFactory() {
        // Utility factory class; prevent instantiation.
    }

    /**
     * Creates a concrete {@link Course} instance for types without lab hours
     * ({@link CourseType#CORE} and {@link CourseType#ELECTIVE}).
     *
     * @param type        course category (must not be null or {@link CourseType#LAB})
     * @param code        unique course code
     * @param title       course title
     * @param creditHours credit hours (> 0)
     * @param capacity    enrollment capacity (> 0)
     * @return concrete {@link Course} instance
     */
    public static Course createCourse(CourseType type, String code, String title, int creditHours, int capacity) {
        return createCourse(type, code, title, creditHours, capacity, 0);
    }

    /**
     * Creates a concrete {@link Course} instance based on {@link CourseType}.
     * {@code labHours} must be {@code > 0} for {@link CourseType#LAB} and is ignored for other types.
     *
     * @param type        course category (must not be null)
     * @param code        unique course code
     * @param title       course title
     * @param creditHours credit hours (> 0)
     * @param capacity    enrollment capacity (> 0)
     * @param labHours    extra lab hours (must be > 0 when {@code type == CourseType.LAB})
     * @return concrete {@link Course} instance
     */
    public static Course createCourse(CourseType type, String code, String title,
                                      int creditHours, int capacity, int labHours) {
        if (type == null) {
            throw new IllegalArgumentException("Course type must not be null.");
        }
        return switch (type) {
            case CORE -> new CoreCourse(code, title, creditHours, capacity);
            case ELECTIVE -> new ElectiveCourse(code, title, creditHours, capacity);
            case LAB -> {
                if (labHours <= 0) {
                    throw new IllegalArgumentException("Lab hours must be greater than 0 for lab courses.");
                }
                yield new LabCourse(code, title, creditHours, capacity, labHours);
            }
        };
    }
}
