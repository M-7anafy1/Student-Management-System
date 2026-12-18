package com.university.model;

/**
 * Represents a graduate student with a maximum of 12 credit hours per term and a required thesis topic.
 * Design pattern: Concrete product for the Factory pattern ({@link com.university.factory.StudentFactory}).
 */
public class GraduateStudent extends Student {

    public static final int MAX_CREDITS = 12;

    private String thesisTopic;

    /**
     * Creates a graduate student.
     * <p>Note: Do not invoke directly outside {@link com.university.factory.StudentFactory}.</p>
     *
     * @param id          unique student identifier
     * @param name        student full name
     * @param email       student email address
     * @param thesisTopic research thesis topic (non-blank)
     */
    public GraduateStudent(String id, String name, String email, String thesisTopic) {
        super(id, name, email, StudentType.GRADUATE);
        this.thesisTopic = requireNonBlank(thesisTopic, "Thesis topic");
    }

    @Override
    public int getMaxCredits() {
        return MAX_CREDITS;
    }

    public String getThesisTopic() {
        return thesisTopic;
    }

    public void setThesisTopic(String thesisTopic) {
        this.thesisTopic = requireNonBlank(thesisTopic, "Thesis topic");
    }

    @Override
    public String toString() {
        return String.format("%s[id=%s, name=%s, email=%s, type=%s, maxCredits=%d, thesisTopic=%s]",
                getClass().getSimpleName(), getId(), getName(), getEmail(), getType(), getMaxCredits(), thesisTopic);
    }
}
