package com.university.singleton;

import com.university.database.DatabaseManager;
import com.university.model.Grade;
import com.university.observer.CourseDroppedEvent;
import com.university.observer.GradeChangedEvent;
import com.university.observer.GradeListener;
import com.university.observer.RegistrationEvent;
import com.university.strategy.CurveGradingStrategy;
import com.university.strategy.PassFailGradingStrategy;
import com.university.strategy.WeightedGradingStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the thread-safe {@link GradeProcessingSystem} Singleton,
 * covering singleton identity, multi-threaded access, enrollment guard, strategy switching,
 * credit-weighted 4.0 GPA calculation, and Observer grade-change notifications.
 * Design pattern: Tests for the Singleton, Strategy, and Observer patterns.
 */
class GradeProcessingSystemTest {

    private static final double EPSILON = 1e-6;

    private GradeProcessingSystem gradeSystem;
    private CourseRegistrationSystem registrationSystem;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        Path dbFile = tempDir.resolve("test_grades.db");
        DatabaseManager.setJdbcUrl("jdbc:sqlite:" + dbFile.toAbsolutePath());
        DatabaseManager.initializeDatabase();

        registrationSystem = CourseRegistrationSystem.getInstance();
        gradeSystem = GradeProcessingSystem.getInstance();
        registrationSystem.clearListeners();
        gradeSystem.clearListeners();
        gradeSystem.setGradingStrategy(new WeightedGradingStrategy());
    }

    @AfterEach
    void tearDown() {
        registrationSystem.clearListeners();
        gradeSystem.clearListeners();
        gradeSystem.setGradingStrategy(new WeightedGradingStrategy());
        DatabaseManager.resetJdbcUrl();
    }

    @Test
    void singletonIdentityAndThreadSafety() throws InterruptedException {
        GradeProcessingSystem first = GradeProcessingSystem.getInstance();
        GradeProcessingSystem second = GradeProcessingSystem.getInstance();
        assertSame(first, second);

        int threads = 12;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneGate = new CountDownLatch(threads);
        Set<GradeProcessingSystem> instances = Collections.newSetFromMap(new ConcurrentHashMap<>());

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    startGate.await();
                    instances.add(GradeProcessingSystem.getInstance());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneGate.countDown();
                }
            });
        }

        startGate.countDown();
        assertTrue(doneGate.await(5, TimeUnit.SECONDS));
        pool.shutdownNow();

        assertEquals(1, instances.size());
        assertSame(first, instances.iterator().next());
    }

    @Test
    void rejectsRecordingGradeForNonEnrolledStudent() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> gradeSystem.recordGrade("S101", "CS101", 80.0, 85.0, 90.0));
        assertTrue(ex.getMessage().toLowerCase().contains("not enrolled"));
    }

    @Test
    void recordsGradesSwitchesStrategiesAndNotifiesObservers() {
        List<GradeChangedEvent> events = new ArrayList<>();
        gradeSystem.addListener(new GradeListener() {
            @Override
            public void onGradeChanged(GradeChangedEvent event) {
                events.add(event);
            }

            @Override
            public void onCourseRegistered(RegistrationEvent event) {
                // Not exercised here.
            }

            @Override
            public void onCourseDropped(CourseDroppedEvent event) {
                // Not exercised here.
            }
        });

        registrationSystem.registerStudent("S101", "CS101");

        // Weighted: 80*0.2 + 85*0.3 + 90*0.5 = 16 + 25.5 + 45 = 86.5 -> B
        Grade recorded = gradeSystem.recordGrade("S101", "CS101", 80.0, 85.0, 90.0);
        assertEquals(86.5, gradeSystem.calculateFinalScore(recorded), EPSILON);
        assertEquals("B", gradeSystem.calculateLetterGrade(recorded));
        assertEquals(1, events.size());
        assertEquals("B", events.get(0).gradeLabel());

        // Switch to Curve: 86.5 + 5 = 91.5 -> A
        gradeSystem.setGradingStrategy(new CurveGradingStrategy());
        assertEquals(91.5, gradeSystem.calculateFinalScore(recorded), EPSILON);
        assertEquals("A", gradeSystem.calculateLetterGrade(recorded));

        // Re-record under Curve and verify Observer event reflects Curve promotion
        gradeSystem.recordGrade("S101", "CS101", 80.0, 85.0, 90.0);
        assertEquals(2, events.size());
        assertEquals(91.5, events.get(1).finalScore(), EPSILON);
        assertEquals("A", events.get(1).gradeLabel());

        // Switch to PassFail: 86.5 >= 60 -> Pass
        gradeSystem.setGradingStrategy(new PassFailGradingStrategy());
        assertEquals("Pass", gradeSystem.calculateLetterGrade(recorded));
    }

    @Test
    void calculatesCreditWeightedGpaAndZeroWhenNoGrades() {
        // Student with no recorded grades -> 0.0
        assertEquals(0.0, gradeSystem.calculateGpa("S102"), EPSILON);

        // Enroll S101 in CS101 (3 credits) and HUM105 (2 credits) - non-overlapping seeded courses
        registrationSystem.registerStudent("S101", "CS101");
        registrationSystem.registerStudent("S101", "HUM105");

        // CS101 (3 credits): score = 92.0 -> A (4.0) => 12.0 quality points
        gradeSystem.recordGrade("S101", "CS101", 92.0, 92.0, 92.0);
        // HUM105 (2 credits): score = 85.0 -> B (3.0) => 6.0 quality points
        gradeSystem.recordGrade("S101", "HUM105", 85.0, 85.0, 85.0);

        // Weighted GPA = (4.0*3 + 3.0*2) / (3 + 2) = 18.0 / 5.0 = 3.6
        assertEquals(3.6, gradeSystem.calculateGpa("S101"), EPSILON);

        // Under Curve strategy: HUM105 becomes 90.0 -> A (4.0), so GPA becomes 4.0
        assertEquals(4.0, gradeSystem.calculateGpa("S101", new CurveGradingStrategy()), EPSILON);
    }
}
