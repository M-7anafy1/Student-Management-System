package com.university.strategy;

import com.university.model.Grade;

import java.util.Objects;

/**
 * Strategy interface defining interchangeable algorithms for calculating a student's final score
 * and grade label from raw assessment scores.
 * Design pattern: Strategy pattern (Strategy interface).
 */
public interface GradingStrategy {

    double ASSIGNMENTS_WEIGHT = 0.20;
    double MIDTERM_WEIGHT = 0.30;
    double FINAL_EXAM_WEIGHT = 0.50;

    /**
     * Calculates the final numerical score (0.0 to 100.0) for the given grade record.
     *
     * @param grade student's raw assessment scores (non-null)
     * @return calculated final score
     */
    double calculateScore(Grade grade);

    /**
     * Determines the human-readable grade label (e.g., letter grade {@code A-F} or {@code Pass}/{@code Fail}).
     *
     * @param grade student's raw assessment scores (non-null)
     * @return grade label
     */
    String getGradeLabel(Grade grade);

    /**
     * Returns a display-friendly name for this grading strategy.
     *
     * @return strategy name
     */
    String getStrategyName();

    /**
     * Computes the standard weighted score (20% assignments, 30% midterm, 50% final exam).
     *
     * @param grade raw assessment scores (non-null)
     * @return weighted score
     */
    static double computeWeightedScore(Grade grade) {
        Objects.requireNonNull(grade, "Grade must not be null.");
        return grade.getAssignments() * ASSIGNMENTS_WEIGHT
                + grade.getMidterm() * MIDTERM_WEIGHT
                + grade.getFinalExam() * FINAL_EXAM_WEIGHT;
    }

    /**
     * Converts a numerical score to a standard letter grade ({@code A >= 90}, {@code B >= 80},
     * {@code C >= 70}, {@code D >= 60}, else {@code F}).
     *
     * @param score numerical score
     * @return letter grade string
     */
    static String toLetterGrade(double score) {
        if (score >= 90.0) {
            return "A";
        }
        if (score >= 80.0) {
            return "B";
        }
        if (score >= 70.0) {
            return "C";
        }
        if (score >= 60.0) {
            return "D";
        }
        return "F";
    }
}
