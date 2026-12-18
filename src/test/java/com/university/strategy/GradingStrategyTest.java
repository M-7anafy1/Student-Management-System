package com.university.strategy;

import com.university.model.Grade;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Unit tests verifying all three {@link GradingStrategy} implementations
 * ({@link WeightedGradingStrategy}, {@link CurveGradingStrategy}, and {@link PassFailGradingStrategy}).
 * Design pattern: Tests for the Strategy pattern.
 */
class GradingStrategyTest {

    private static final double EPSILON = 1e-6;

    @Test
    void weightedStrategyComputesExactWeightsAndBoundaries() {
        GradingStrategy strategy = new WeightedGradingStrategy();
        assertFalse(strategy.getStrategyName().isBlank());

        // 80*0.20 + 70*0.30 + 90*0.50 = 16 + 21 + 45 = 82.0
        Grade mixed = new Grade("S101", "CS101", 80.0, 70.0, 90.0);
        assertEquals(82.0, strategy.calculateScore(mixed), EPSILON);
        assertEquals("B", strategy.getGradeLabel(mixed));

        // 0 and 100 boundaries
        Grade zero = new Grade("S101", "CS101", 0.0, 0.0, 0.0);
        assertEquals(0.0, strategy.calculateScore(zero), EPSILON);
        assertEquals("F", strategy.getGradeLabel(zero));

        Grade perfect = new Grade("S101", "CS101", 100.0, 100.0, 100.0);
        assertEquals(100.0, strategy.calculateScore(perfect), EPSILON);
        assertEquals("A", strategy.getGradeLabel(perfect));
    }

    @Test
    void weightedStrategyMatchesAllLetterThresholds() {
        GradingStrategy strategy = new WeightedGradingStrategy();

        assertEquals("A", strategy.getGradeLabel(uniformGrade(90.0)));
        assertEquals("B", strategy.getGradeLabel(uniformGrade(89.9)));
        assertEquals("B", strategy.getGradeLabel(uniformGrade(80.0)));
        assertEquals("C", strategy.getGradeLabel(uniformGrade(70.0)));
        assertEquals("D", strategy.getGradeLabel(uniformGrade(60.0)));
        assertEquals("F", strategy.getGradeLabel(uniformGrade(59.9)));
    }

    @Test
    void curveStrategyAddsFiveCapsAtHundredAndPromotesThresholds() {
        GradingStrategy strategy = new CurveGradingStrategy();
        assertFalse(strategy.getStrategyName().isBlank());

        // 86 -> 91 => promoted from B to A
        Grade promoted = uniformGrade(86.0);
        assertEquals(91.0, strategy.calculateScore(promoted), EPSILON);
        assertEquals("A", strategy.getGradeLabel(promoted));

        // 97 + 5 -> capped at 100
        Grade nearMax = uniformGrade(97.0);
        assertEquals(100.0, strategy.calculateScore(nearMax), EPSILON);
        assertEquals("A", strategy.getGradeLabel(nearMax));

        // 100 + 5 -> capped at 100
        Grade atMax = uniformGrade(100.0);
        assertEquals(100.0, strategy.calculateScore(atMax), EPSILON);
        assertEquals("A", strategy.getGradeLabel(atMax));

        // 54 + 5 = 59 -> still F; 55 + 5 = 60 -> promoted to D
        assertEquals("F", strategy.getGradeLabel(uniformGrade(54.0)));
        assertEquals("D", strategy.getGradeLabel(uniformGrade(55.0)));
    }

    @Test
    void passFailStrategyHandlesPassThresholdBoundaries() {
        GradingStrategy strategy = new PassFailGradingStrategy();
        assertFalse(strategy.getStrategyName().isBlank());

        Grade justBelow = uniformGrade(59.9);
        assertEquals(59.9, strategy.calculateScore(justBelow), EPSILON);
        assertEquals("Fail", strategy.getGradeLabel(justBelow));

        Grade exactPass = uniformGrade(60.0);
        assertEquals(60.0, strategy.calculateScore(exactPass), EPSILON);
        assertEquals("Pass", strategy.getGradeLabel(exactPass));

        Grade perfect = uniformGrade(100.0);
        assertEquals(100.0, strategy.calculateScore(perfect), EPSILON);
        assertEquals("Pass", strategy.getGradeLabel(perfect));
    }

    private static Grade uniformGrade(double score) {
        return new Grade("S101", "CS101", score, score, score);
    }
}
