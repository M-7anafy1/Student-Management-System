package com.university.model;

/**
 * Represents a laboratory course with additional weekly lab hours on top of credit hours.
 * Design pattern: Concrete product for the Factory pattern ({@link com.university.factory.CourseFactory}).
 */
public class LabCourse extends Course {

    private int labHours;

    /**
     * Creates a laboratory course.
     * <p>Note: Do not invoke directly outside {@link com.university.factory.CourseFactory}.</p>
     *
     * @param code        unique course code
     * @param title       course title
     * @param creditHours credit hours (> 0)
     * @param capacity    enrollment capacity (> 0)
     * @param labHours    extra lab hours (> 0)
     */
    public LabCourse(String code, String title, int creditHours, int capacity, int labHours) {
        super(code, title, creditHours, capacity, CourseType.LAB);
        this.labHours = requirePositive(labHours, "Lab hours");
    }

    public int getLabHours() {
        return labHours;
    }

    public void setLabHours(int labHours) {
        this.labHours = requirePositive(labHours, "Lab hours");
    }

    /**
     * Returns total contact/effort hours combining credit hours and lab hours.
     *
     * @return {@code creditHours + labHours}
     */
    public int getTotalHours() {
        return getCreditHours() + labHours;
    }

    @Override
    public String toString() {
        return String.format("%s[code=%s, title=%s, creditHours=%d, labHours=%d, totalHours=%d, capacity=%d, type=%s]",
                getClass().getSimpleName(), getCode(), getTitle(), getCreditHours(),
                labHours, getTotalHours(), getCapacity(), getType());
    }
}
