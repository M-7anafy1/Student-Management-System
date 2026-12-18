package com.university.model;

/**
 * Represents a full-time undergraduate student with a maximum of 18 credit hours per term.
 * Design pattern: Concrete product for the Factory pattern ({@link com.university.factory.StudentFactory}).
 */
public class UndergraduateStudent extends Student {

    public static final int MAX_CREDITS = 18;

    /**
     * Creates an undergraduate student.
     * <p>Note: Do not invoke directly outside {@link com.university.factory.StudentFactory}.</p>
     *
     * @param id    unique student identifier
     * @param name  student full name
     * @param email student email address
     */
    public UndergraduateStudent(String id, String name, String email) {
        super(id, name, email, StudentType.UNDERGRADUATE);
    }

    @Override
    public int getMaxCredits() {
        return MAX_CREDITS;
    }
}
