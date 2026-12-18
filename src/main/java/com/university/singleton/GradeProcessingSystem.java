package com.university.singleton;

import com.university.model.Course;
import com.university.model.Grade;
import com.university.observer.AcademicEventPublisher;
import com.university.observer.GradeChangedEvent;
import com.university.observer.GradeListener;
import com.university.repository.CourseRepository;
import com.university.repository.EnrollmentRepository;
import com.university.repository.GradeRepository;
import com.university.strategy.GradingStrategy;
import com.university.strategy.WeightedGradingStrategy;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Thread-safe Singleton providing uniform grade recording, strategy-based score/letter evaluation,
 * credit-weighted 4.0 GPA calculation, and grade change notifications.
 * Design pattern: Singleton pattern (thread-safe via {@code volatile} double-checked locking;
 * acts as Strategy Context for {@link GradingStrategy}).
 */
public final class GradeProcessingSystem {

    private static volatile GradeProcessingSystem instance;

    private final GradeRepository gradeRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final AcademicEventPublisher eventPublisher;

    private volatile GradingStrategy activeStrategy;

    private GradeProcessingSystem() {
        this.gradeRepository = new GradeRepository();
        this.enrollmentRepository = new EnrollmentRepository();
        this.courseRepository = new CourseRepository();
        this.eventPublisher = new AcademicEventPublisher();
        this.activeStrategy = new WeightedGradingStrategy();
    }

    /**
     * Returns the single shared instance of {@link GradeProcessingSystem}.
     *
     * @return singleton instance
     */
    public static GradeProcessingSystem getInstance() {
        GradeProcessingSystem local = instance;
        if (local == null) {
            synchronized (GradeProcessingSystem.class) {
                local = instance;
                if (local == null) {
                    local = new GradeProcessingSystem();
                    instance = local;
                }
            }
        }
        return local;
    }

    public GradingStrategy getGradingStrategy() {
        return activeStrategy;
    }

    public void setGradingStrategy(GradingStrategy strategy) {
        this.activeStrategy = Objects.requireNonNull(strategy, "Grading strategy must not be null.");
    }

    /**
     * Records or updates a student's grade for an enrolled course, evaluates it with the active strategy,
     * persists it to SQLite, and notifies subscribed observers.
     *
     * @param studentId   student identifier
     * @param courseCode  course code
     * @param assignments assignments score in [0.0, 100.0]
     * @param midterm     midterm score in [0.0, 100.0]
     * @param finalExam   final exam score in [0.0, 100.0]
     * @return persisted {@link Grade}
     */
    public synchronized Grade recordGrade(String studentId, String courseCode,
                                          double assignments, double midterm, double finalExam) {
        return recordGrade(new Grade(studentId, courseCode, assignments, midterm, finalExam));
    }

    /**
     * Records or updates the given {@link Grade} after verifying the student is enrolled in the course.
     *
     * @param grade validated grade object
     * @return persisted {@link Grade}
     * @throws IllegalStateException if the student is not enrolled in the course
     */
    public synchronized Grade recordGrade(Grade grade) {
        Objects.requireNonNull(grade, "Grade must not be null.");
        if (!enrollmentRepository.isEnrolled(grade.getStudentId(), grade.getCourseCode())) {
            throw new IllegalStateException(
                    "Cannot record grade: student " + grade.getStudentId()
                            + " is not enrolled in " + grade.getCourseCode() + ".");
        }

        gradeRepository.saveOrUpdate(grade);

        GradingStrategy strategy = activeStrategy;
        double finalScore = strategy.calculateScore(grade);
        String label = strategy.getGradeLabel(grade);
        eventPublisher.notifyGradeChanged(GradeChangedEvent.of(
                grade.getStudentId(), grade.getCourseCode(), finalScore, label, strategy.getStrategyName()));
        return grade;
    }

    public double calculateFinalScore(Grade grade) {
        return calculateFinalScore(grade, activeStrategy);
    }

    public double calculateFinalScore(Grade grade, GradingStrategy strategy) {
        Objects.requireNonNull(grade, "Grade must not be null.");
        Objects.requireNonNull(strategy, "Grading strategy must not be null.");
        return strategy.calculateScore(grade);
    }

    public String calculateLetterGrade(Grade grade) {
        return calculateLetterGrade(grade, activeStrategy);
    }

    public String calculateLetterGrade(Grade grade, GradingStrategy strategy) {
        Objects.requireNonNull(grade, "Grade must not be null.");
        Objects.requireNonNull(strategy, "Grading strategy must not be null.");
        return strategy.getGradeLabel(grade);
    }

    /**
     * Maps a numerical score to a letter grade ({@code A >= 90}, {@code B >= 80},
     * {@code C >= 70}, {@code D >= 60}, else {@code F}).
     *
     * @param score numerical score
     * @return letter grade
     */
    public String toLetterGrade(double score) {
        return GradingStrategy.toLetterGrade(score);
    }

    /**
     * Maps a letter grade ({@code A-F}) to its 4.0 GPA scale grade points.
     *
     * @param letterGrade letter grade string
     * @return grade points on a 4.0 scale
     */
    public double toGradePoints(String letterGrade) {
        if (letterGrade == null) {
            return 0.0;
        }
        return switch (letterGrade) {
            case "A" -> 4.0;
            case "B" -> 3.0;
            case "C" -> 2.0;
            case "D" -> 1.0;
            default -> 0.0;
        };
    }

    /**
     * Calculates the student's 4.0-scale GPA weighted by course credit hours using the active grading strategy.
     * Returns {@code 0.0} when the student has no recorded grades.
     *
     * @param studentId student identifier
     * @return credit-weighted GPA on a 4.0 scale
     */
    public double calculateGpa(String studentId) {
        return calculateGpa(studentId, activeStrategy);
    }

    /**
     * Calculates the student's 4.0-scale GPA weighted by course credit hours using the supplied strategy.
     *
     * @param studentId student identifier
     * @param strategy  grading strategy used to compute each course's score
     * @return credit-weighted GPA on a 4.0 scale, or {@code 0.0} if no grades exist
     */
    public double calculateGpa(String studentId, GradingStrategy strategy) {
        if (studentId == null || studentId.isBlank()) {
            throw new IllegalArgumentException("Student ID must not be blank.");
        }
        Objects.requireNonNull(strategy, "Grading strategy must not be null.");

        List<Grade> grades = gradeRepository.findByStudent(studentId.trim());
        if (grades.isEmpty()) {
            return 0.0;
        }

        double weightedPoints = 0.0;
        int totalCredits = 0;
        for (Grade grade : grades) {
            Optional<Course> courseOpt = courseRepository.findByCode(grade.getCourseCode());
            if (courseOpt.isPresent()) {
                int credits = courseOpt.get().getCreditHours();
                double score = strategy.calculateScore(grade);
                double points = toGradePoints(toLetterGrade(score));
                weightedPoints += points * credits;
                totalCredits += credits;
            }
        }
        return totalCredits == 0 ? 0.0 : weightedPoints / totalCredits;
    }

    public Optional<Grade> findGrade(String studentId, String courseCode) {
        return gradeRepository.findByStudentAndCourse(studentId, courseCode);
    }

    public List<Grade> getGradesByStudent(String studentId) {
        return gradeRepository.findByStudent(studentId);
    }

    public List<Grade> getGradesByCourse(String courseCode) {
        return gradeRepository.findByCourse(courseCode);
    }

    public AcademicEventPublisher getEventPublisher() {
        return eventPublisher;
    }

    public void addListener(GradeListener listener) {
        eventPublisher.addListener(Objects.requireNonNull(listener, "Listener must not be null."));
    }

    public void removeListener(GradeListener listener) {
        eventPublisher.removeListener(listener);
    }

    public void clearListeners() {
        eventPublisher.clearListeners();
    }
}
