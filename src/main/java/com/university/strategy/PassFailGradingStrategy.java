package com.university.strategy;

import com.university.model.Grade;

/**
 * Pass/Fail grading strategy that computes the weighted score (20/30/50) and assigns
 * {@code "Pass"} for scores {@code >= 60.0} and {@code "Fail"} otherwise.
 * Design pattern: Strategy pattern (Concrete Strategy).
 */
public class PassFailGradingStrategy implements GradingStrategy {

    public static final double PASS_THRESHOLD = 60.0;

    @Override
    public double calculateScore(Grade grade) {
        return GradingStrategy.computeWeightedScore(grade);
    }

    @Override
    public String getGradeLabel(Grade grade) {
        return calculateScore(grade) >= PASS_THRESHOLD ? "Pass" : "Fail";
    }

    @Override
    public String getStrategyName() {
        return "Pass/Fail (>= 60)";
    }

    @Override
    public String toString() {
        return getStrategyName();
    }
}
