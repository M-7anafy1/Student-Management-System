package com.university.singleton;

import com.university.database.DatabaseManager;
import com.university.factory.CourseFactory;
import com.university.model.CourseType;
import com.university.observer.CourseDroppedEvent;
import com.university.observer.GradeChangedEvent;
import com.university.observer.GradeListener;
import com.university.observer.RegistrationEvent;
import com.university.repository.CourseRepository;
import com.university.repository.GradeRepository;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the thread-safe {@link CourseRegistrationSystem} Singleton,
 * covering singleton identity, multi-threaded access, all four registration business rules,
 * drop behavior, and Observer event delivery on an isolated temporary SQLite database.
 * Design pattern: Tests for the Singleton and Observer patterns.
 */
class CourseRegistrationSystemTest {

    private CourseRegistrationSystem registrationSystem;
    private CourseRepository courseRepository;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        Path dbFile = tempDir.resolve("test_registration.db");
        DatabaseManager.setJdbcUrl("jdbc:sqlite:" + dbFile.toAbsolutePath());
        DatabaseManager.initializeDatabase();

        registrationSystem = CourseRegistrationSystem.getInstance();
        registrationSystem.clearListeners();
        courseRepository = new CourseRepository();
    }

    @AfterEach
    void tearDown() {
        registrationSystem.clearListeners();
        GradeProcessingSystem.getInstance().clearListeners();
        DatabaseManager.resetJdbcUrl();
    }

    @Test
    void singletonIdentityAndThreadSafety() throws InterruptedException {
        CourseRegistrationSystem first = CourseRegistrationSystem.getInstance();
        CourseRegistrationSystem second = CourseRegistrationSystem.getInstance();
        assertSame(first, second);

        int threads = 12;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneGate = new CountDownLatch(threads);
        Set<CourseRegistrationSystem> instances = Collections.newSetFromMap(new ConcurrentHashMap<>());

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    startGate.await();
                    instances.add(CourseRegistrationSystem.getInstance());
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
    void rejectsDuplicateEnrollmentWithClearMessage() {
        registrationSystem.registerStudent("S101", "CS101");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> registrationSystem.registerStudent("S101", "CS101"));
        assertTrue(ex.getMessage().toLowerCase().contains("duplicate"));
    }

    @Test
    void rejectsRegistrationWhenCourseIsFull() {
        courseRepository.save(CourseFactory.createCourse(
                CourseType.ELECTIVE, "CAP101", "Tiny Seminar", 2, 1, 0));

        registrationSystem.registerStudent("S101", "CAP101");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> registrationSystem.registerStudent("S102", "CAP101"));
        assertTrue(ex.getMessage().toLowerCase().contains("full"));
    }

    @Test
    void enforcesCreditLimitsForUndergraduateGraduateAndPartTime() {
        // Create unscheduled courses so timetable overlaps do not interfere with credit limit tests.
        for (int i = 1; i <= 7; i++) {
            courseRepository.save(CourseFactory.createCourse(
                    CourseType.ELECTIVE, "CRD" + i, "Credit Test " + i, 3, 20, 0));
        }

        // Part-time student S301: max 6 credits
        registrationSystem.registerStudent("S301", "CRD1"); // 3
        registrationSystem.registerStudent("S301", "CRD2"); // 6
        assertEquals(6, registrationSystem.getCurrentCredits("S301"));
        IllegalStateException partTimeEx = assertThrows(IllegalStateException.class,
                () -> registrationSystem.registerStudent("S301", "CRD3")); // would be 9 > 6
        assertTrue(partTimeEx.getMessage().toLowerCase().contains("credit limit"));

        // Graduate student S201: max 12 credits
        registrationSystem.registerStudent("S201", "CRD1"); // 3
        registrationSystem.registerStudent("S201", "CRD2"); // 6
        registrationSystem.registerStudent("S201", "CRD3"); // 9
        registrationSystem.registerStudent("S201", "CRD4"); // 12
        assertEquals(12, registrationSystem.getCurrentCredits("S201"));
        IllegalStateException gradEx = assertThrows(IllegalStateException.class,
                () -> registrationSystem.registerStudent("S201", "CRD5")); // would be 15 > 12
        assertTrue(gradEx.getMessage().toLowerCase().contains("credit limit"));

        // Undergraduate student S101: max 18 credits
        for (int i = 1; i <= 6; i++) {
            registrationSystem.registerStudent("S101", "CRD" + i);
        }
        assertEquals(18, registrationSystem.getCurrentCredits("S101"));
        IllegalStateException undergradEx = assertThrows(IllegalStateException.class,
                () -> registrationSystem.registerStudent("S101", "CRD7")); // would be 21 > 18
        assertTrue(undergradEx.getMessage().toLowerCase().contains("credit limit"));
    }

    @Test
    void rejectsTimetableConflictWithClearMessage() {
        // Seeded CS101 (Mon 09:00-10:30) overlaps seeded CS310 (Mon 10:00-11:30).
        registrationSystem.registerStudent("S101", "CS101");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> registrationSystem.registerStudent("S101", "CS310"));
        assertTrue(ex.getMessage().toLowerCase().contains("conflict"));
    }

    @Test
    void enrollAndDropNotifyListenersAndCleanUpGrades() {
        List<RegistrationEvent> registeredEvents = new ArrayList<>();
        List<CourseDroppedEvent> droppedEvents = new ArrayList<>();

        registrationSystem.addListener(new GradeListener() {
            @Override
            public void onGradeChanged(GradeChangedEvent event) {
                // Not exercised here.
            }

            @Override
            public void onCourseRegistered(RegistrationEvent event) {
                registeredEvents.add(event);
            }

            @Override
            public void onCourseDropped(CourseDroppedEvent event) {
                droppedEvents.add(event);
            }
        });

        registrationSystem.registerStudent("S101", "CS201");
        assertTrue(registrationSystem.isEnrolled("S101", "CS201"));
        assertEquals(1, registrationSystem.getEnrollmentCount("CS201"));
        assertEquals(1, registeredEvents.size());
        assertEquals("S101", registeredEvents.get(0).studentId());
        assertEquals("CS201", registeredEvents.get(0).courseCode());

        // Record a grade, then drop the course and verify the grade is also cleaned up
        GradeProcessingSystem.getInstance().recordGrade("S101", "CS201", 90.0, 90.0, 90.0);
        assertTrue(new GradeRepository().findByStudentAndCourse("S101", "CS201").isPresent());

        registrationSystem.dropCourse("S101", "CS201");
        assertFalse(registrationSystem.isEnrolled("S101", "CS201"));
        assertEquals(0, registrationSystem.getEnrollmentCount("CS201"));
        assertTrue(new GradeRepository().findByStudentAndCourse("S101", "CS201").isEmpty());
        assertEquals(1, droppedEvents.size());
        assertEquals("S101", droppedEvents.get(0).studentId());
        assertEquals("CS201", droppedEvents.get(0).courseCode());
    }
}
