package com.university.model;

/**
 * Represents a part-time student with a maximum of 6 credit hours per term.
 * Design pattern: Concrete product for the Factory pattern ({@link com.university.factory.StudentFactory}).
 */
public class PartTimeStudent extends Student {

    public static final int MAX_CREDITS = 6;

    /**
     * Creates a part-time student.
     * <p>Note: Do not invoke directly outside {@link com.university.factory.StudentFactory}.</p>
     *
     * @param id    unique student identifier
     * @param name  student full name
     * @param email student email address
     */
    public PartTimeStudent(String id, String name, String email) {
        super(id, name, email, StudentType.PART_TIME);
    }

    @Override
    public int getMaxCredits() {
        return MAX_CREDITS;
    }
}
