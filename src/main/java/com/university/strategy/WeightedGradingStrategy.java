package com.university.strategy;

import com.university.model.Grade;

/**
 * Standard weighted grading strategy using 20% assignments, 30% midterm, and 50% final exam,
 * mapped to letter grades {@code A} through {@code F}.
 * Design pattern: Strategy pattern (Concrete Strategy).
 */
public class WeightedGradingStrategy implements GradingStrategy {

    @Override
    public double calculateScore(Grade grade) {
        return GradingStrategy.computeWeightedScore(grade);
    }

    @Override
    public String getGradeLabel(Grade grade) {
        return GradingStrategy.toLetterGrade(calculateScore(grade));
    }

    @Override
    public String getStrategyName() {
        return "Weighted (20/30/50)";
    }

    @Override
    public String toString() {
        return getStrategyName();
    }
}
