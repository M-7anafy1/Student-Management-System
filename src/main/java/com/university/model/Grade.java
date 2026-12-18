package com.university.model;

import java.util.Objects;

/**
 * Domain model holding raw assessment scores for a student in a specific course.
 * Maps to the {@code grades(student_id, course_code, assignments, midterm, final_exam)} table.
 * Final score, letter grade, and GPA computations are intentionally deferred to Phase 3 strategies.
 * Design pattern: Domain model (none).
 */
public class Grade {

    public static final double MIN_SCORE = 0.0;
    public static final double MAX_SCORE = 100.0;

    private final String studentId;
    private final String courseCode;
    private double assignments;
    private double midterm;
    private double finalExam;

    /**
     * Creates a grade record with scores validated to be within {@code [0.0, 100.0]}.
     *
     * @param studentId   student identifier (non-blank)
     * @param courseCode  course code (non-blank)
     * @param assignments assignments score in [0.0, 100.0]
     * @param midterm     midterm score in [0.0, 100.0]
     * @param finalExam   final exam score in [0.0, 100.0]
     */
    public Grade(String studentId, String courseCode, double assignments, double midterm, double finalExam) {
        this.studentId = requireNonBlank(studentId, "Student ID");
        this.courseCode = requireNonBlank(courseCode, "Course code");
        this.assignments = validateScore(assignments, "Assignments");
        this.midterm = validateScore(midterm, "Midterm");
        this.finalExam = validateScore(finalExam, "Final exam");
    }

    public String getStudentId() {
        return studentId;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public double getAssignments() {
        return assignments;
    }

    public void setAssignments(double assignments) {
        this.assignments = validateScore(assignments, "Assignments");
    }

    public double getMidterm() {
        return midterm;
    }

    public void setMidterm(double midterm) {
        this.midterm = validateScore(midterm, "Midterm");
    }

    public double getFinalExam() {
        return finalExam;
    }

    public void setFinalExam(double finalExam) {
        this.finalExam = validateScore(finalExam, "Final exam");
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }

    private static double validateScore(double score, String label) {
        if (Double.isNaN(score) || score < MIN_SCORE || score > MAX_SCORE) {
            throw new IllegalArgumentException(
                    label + " score must be between " + MIN_SCORE + " and " + MAX_SCORE + ", got: " + score);
        }
        return score;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Grade other)) {
            return false;
        }
        return Objects.equals(studentId, other.studentId) && Objects.equals(courseCode, other.courseCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(studentId, courseCode);
    }

    @Override
    public String toString() {
        return String.format("Grade[studentId=%s, courseCode=%s, assignments=%.2f, midterm=%.2f, finalExam=%.2f]",
                studentId, courseCode, assignments, midterm, finalExam);
    }
}
