package com.university.strategy;

import com.university.model.Grade;

/**
 * Curved grading strategy that adds a 5-point boost to the weighted score, capped at 100.0,
 * and maps the result to letter grades {@code A} through {@code F}.
 * Design pattern: Strategy pattern (Concrete Strategy).
 */
public class CurveGradingStrategy implements GradingStrategy {

    public static final double CURVE_BONUS = 5.0;
    public static final double MAX_SCORE = 100.0;

    @Override
    public double calculateScore(Grade grade) {
        return Math.min(MAX_SCORE, GradingStrategy.computeWeightedScore(grade) + CURVE_BONUS);
    }

    @Override
    public String getGradeLabel(Grade grade) {
        return GradingStrategy.toLetterGrade(calculateScore(grade));
    }

    @Override
    public String getStrategyName() {
        return "Curve (+5, max 100)";
    }

    @Override
    public String toString() {
        return getStrategyName();
    }
}
