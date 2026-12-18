package com.university.facade;

import com.university.database.DatabaseManager;
import com.university.factory.CourseFactory;
import com.university.factory.StudentFactory;
import com.university.model.Course;
import com.university.model.CourseType;
import com.university.model.Grade;
import com.university.model.Student;
import com.university.model.StudentType;
import com.university.model.TimeSlot;
import com.university.observer.GradeListener;
import com.university.observer.StudentNotifier;
import com.university.repository.CourseRepository;
import com.university.repository.StudentRepository;
import com.university.repository.TimeSlotRepository;
import com.university.singleton.CourseRegistrationSystem;
import com.university.singleton.GradeProcessingSystem;
import com.university.strategy.CurveGradingStrategy;
import com.university.strategy.GradingStrategy;
import com.university.strategy.PassFailGradingStrategy;
import com.university.strategy.WeightedGradingStrategy;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Unified Facade providing the single entry point for all UI controllers and external clients.
 * Coordinates {@link DatabaseManager}, factories, repositories, both Singletons
 * ({@link CourseRegistrationSystem} and {@link GradeProcessingSystem}), grading strategies,
 * and Observer notifications without exposing subsystem complexity to the UI layer.
 * Design pattern: Facade pattern.
 */
public class UniversityFacade {

    private static final StudentNotifier SHARED_NOTIFIER = new StudentNotifier();

    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final CourseRegistrationSystem registrationSystem;
    private final GradeProcessingSystem gradeSystem;
    private final List<GradingStrategy> availableStrategies;

    /**
     * Constructs the facade, wires subsystem components, and ensures the shared
     * {@link StudentNotifier} is subscribed to registration and grading events.
     */
    public UniversityFacade() {
        this.studentRepository = new StudentRepository();
        this.courseRepository = new CourseRepository();
        this.timeSlotRepository = new TimeSlotRepository();
        this.registrationSystem = CourseRegistrationSystem.getInstance();
        this.gradeSystem = GradeProcessingSystem.getInstance();
        this.availableStrategies = List.of(
                new WeightedGradingStrategy(),
                new CurveGradingStrategy(),
                new PassFailGradingStrategy()
        );
        this.registrationSystem.addListener(SHARED_NOTIFIER);
        this.gradeSystem.addListener(SHARED_NOTIFIER);
    }

    // --- Initialization ---

    /**
     * Initializes the SQLite schema and seeds baseline sample data idempotently.
     */
    public void initializeSystem() {
        DatabaseManager.initializeDatabase();
    }

    /**
     * Initializes the SQLite schema and seeds the rich Egyptian university demo dataset
     * idempotently for interactive desktop launches.
     */
    public void initializeDemoSystem() {
        DatabaseManager.initializeDemoDatabase();
    }

    // --- Student operations ---

    public Student addStudent(StudentType type, String id, String name, String email, String thesisTopic) {
        Student student = StudentFactory.createStudent(type, id, name, email, thesisTopic);
        if (studentRepository.existsById(student.getId())) {
            throw new IllegalStateException("Student ID already exists: " + student.getId());
        }
        studentRepository.save(student);
        return student;
    }

    public Student updateStudent(StudentType type, String id, String name, String email, String thesisTopic) {
        Student student = StudentFactory.createStudent(type, id, name, email, thesisTopic);
        if (!studentRepository.update(student)) {
            throw new IllegalArgumentException("Student not found: " + student.getId());
        }
        return student;
    }

    public boolean deleteStudent(String id) {
        return studentRepository.deleteById(id);
    }

    public Optional<Student> findStudentById(String id) {
        return studentRepository.findById(id);
    }

    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    public int getStudentCount() {
        return studentRepository.count();
    }

    // --- Course & TimeSlot operations ---

    public Course addCourse(CourseType type, String code, String title,
                            int creditHours, int capacity, int labHours) {
        Course course = CourseFactory.createCourse(type, code, title, creditHours, capacity, labHours);
        if (courseRepository.existsByCode(course.getCode())) {
            throw new IllegalStateException("Course code already exists: " + course.getCode());
        }
        courseRepository.save(course);
        return course;
    }

    public Course updateCourse(CourseType type, String code, String title,
                               int creditHours, int capacity, int labHours) {
        Course course = CourseFactory.createCourse(type, code, title, creditHours, capacity, labHours);
        if (!courseRepository.update(course)) {
            throw new IllegalArgumentException("Course not found: " + course.getCode());
        }
        return course;
    }

    public boolean deleteCourse(String code) {
        return courseRepository.deleteById(code);
    }

    public Optional<Course> findCourseByCode(String code) {
        return courseRepository.findByCode(code);
    }

    public List<Course> getAllCourses() {
        return courseRepository.findAll();
    }

    public int getCourseCount() {
        return courseRepository.count();
    }

    public TimeSlot addTimeSlot(String courseCode, DayOfWeek day, LocalTime startTime, LocalTime endTime) {
        TimeSlot slot = new TimeSlot(courseCode, day, startTime, endTime);
        if (!courseRepository.existsByCode(slot.getCourseCode())) {
            throw new IllegalArgumentException("Course not found: " + slot.getCourseCode());
        }
        return timeSlotRepository.save(slot);
    }

    public List<TimeSlot> getTimeSlotsByCourse(String courseCode) {
        return timeSlotRepository.findByCourse(courseCode);
    }

    public List<TimeSlot> getAllTimeSlots() {
        return timeSlotRepository.findAll();
    }

    public boolean deleteTimeSlot(int id) {
        return timeSlotRepository.deleteById(id);
    }

    // --- Registration operations ---

    public void registerStudent(String studentId, String courseCode) {
        registrationSystem.registerStudent(studentId, courseCode);
    }

    public void dropCourse(String studentId, String courseCode) {
        registrationSystem.dropCourse(studentId, courseCode);
    }

    public boolean isEnrolled(String studentId, String courseCode) {
        return registrationSystem.isEnrolled(studentId, courseCode);
    }

    public List<Course> getEnrolledCourses(String studentId) {
        return registrationSystem.getEnrolledCourses(studentId);
    }

    public List<Student> getEnrolledStudents(String courseCode) {
        return registrationSystem.getEnrolledStudents(courseCode);
    }

    public int getCourseEnrollmentCount(String courseCode) {
        return registrationSystem.getEnrollmentCount(courseCode);
    }

    public int getTotalEnrollmentsCount() {
        return registrationSystem.getTotalEnrollmentsCount();
    }

    public int getStudentCurrentCredits(String studentId) {
        return registrationSystem.getCurrentCredits(studentId);
    }

    public List<TimeSlot> getStudentTimetable(String studentId) {
        return registrationSystem.getStudentTimetable(studentId);
    }

    // --- Grade & Strategy operations ---

    public Grade recordGrade(String studentId, String courseCode,
                             double assignments, double midterm, double finalExam) {
        return gradeSystem.recordGrade(studentId, courseCode, assignments, midterm, finalExam);
    }

    public Optional<Grade> getGrade(String studentId, String courseCode) {
        return gradeSystem.findGrade(studentId, courseCode);
    }

    public List<Grade> getGradesByStudent(String studentId) {
        return gradeSystem.getGradesByStudent(studentId);
    }

    public List<Grade> getGradesByCourse(String courseCode) {
        return gradeSystem.getGradesByCourse(courseCode);
    }

    public void setGradingStrategy(GradingStrategy strategy) {
        gradeSystem.setGradingStrategy(strategy);
    }

    public GradingStrategy getGradingStrategy() {
        return gradeSystem.getGradingStrategy();
    }

    public List<GradingStrategy> getAvailableStrategies() {
        return availableStrategies;
    }

    public double calculateFinalScore(Grade grade) {
        return gradeSystem.calculateFinalScore(grade);
    }

    public double calculateFinalScore(Grade grade, GradingStrategy strategy) {
        return gradeSystem.calculateFinalScore(grade, strategy);
    }

    public String calculateGradeLabel(Grade grade) {
        return gradeSystem.calculateLetterGrade(grade);
    }

    public String calculateGradeLabel(Grade grade, GradingStrategy strategy) {
        return gradeSystem.calculateLetterGrade(grade, strategy);
    }

    public double calculateStudentGpa(String studentId) {
        return gradeSystem.calculateGpa(studentId);
    }

    public double calculateStudentGpa(String studentId, GradingStrategy strategy) {
        return gradeSystem.calculateGpa(studentId, strategy);
    }

    // --- Dashboard read-only analytics ---

    /**
     * Read-only view object pairing a scheduled {@link TimeSlot} with its course title and category
     * for display on the Dashboard timetable card.
     *
     * @param timeSlot    scheduled weekly time slot
     * @param courseTitle display title of the course
     * @param courseType  course category for UI badge styling
     */
    public record UpcomingSlot(TimeSlot timeSlot, String courseTitle, CourseType courseType) {
    }

    /**
     * Computes the average 4.0-scale GPA across all students who have at least one recorded grade.
     *
     * @return average GPA of graded students, or {@code 0.0} if no student has recorded grades
     */
    public double getAverageGpa() {
        double sum = 0.0;
        int gradedStudents = 0;
        for (Student student : studentRepository.findAll()) {
            if (!gradeSystem.getGradesByStudent(student.getId()).isEmpty()) {
                sum += gradeSystem.calculateGpa(student.getId());
                gradedStudents++;
            }
        }
        return gradedStudents == 0 ? 0.0 : sum / gradedStudents;
    }

    /**
     * Builds an ordered distribution of graded students across five GPA buckets:
     * {@code "< 1.0"}, {@code "1.0 - 2.0"}, {@code "2.0 - 3.0"}, {@code "3.0 - 3.5"}, and {@code "3.5 - 4.0"}.
     *
     * @return ordered unmodifiable map of GPA bucket labels to student counts
     */
    public Map<String, Integer> getGpaDistribution() {
        Map<String, Integer> distribution = new LinkedHashMap<>();
        distribution.put("< 1.0", 0);
        distribution.put("1.0 - 2.0", 0);
        distribution.put("2.0 - 3.0", 0);
        distribution.put("3.0 - 3.5", 0);
        distribution.put("3.5 - 4.0", 0);

        for (Student student : studentRepository.findAll()) {
            if (gradeSystem.getGradesByStudent(student.getId()).isEmpty()) {
                continue;
            }
            double gpa = gradeSystem.calculateGpa(student.getId());
            String bucket;
            if (gpa < 1.0) {
                bucket = "< 1.0";
            } else if (gpa < 2.0) {
                bucket = "1.0 - 2.0";
            } else if (gpa < 3.0) {
                bucket = "2.0 - 3.0";
            } else if (gpa < 3.5) {
                bucket = "3.0 - 3.5";
            } else {
                bucket = "3.5 - 4.0";
            }
            distribution.put(bucket, distribution.get(bucket) + 1);
        }
        return Collections.unmodifiableMap(distribution);
    }

    /**
     * Counts current course enrollments grouped by {@link CourseType} in fixed display order
     * ({@code CORE}, {@code ELECTIVE}, {@code LAB}).
     *
     * @return ordered unmodifiable map of course types to enrollment counts
     */
    public Map<CourseType, Integer> getEnrollmentCountsByCourseType() {
        Map<CourseType, Integer> counts = new LinkedHashMap<>();
        counts.put(CourseType.CORE, 0);
        counts.put(CourseType.ELECTIVE, 0);
        counts.put(CourseType.LAB, 0);

        for (Course course : courseRepository.findAll()) {
            int enrolled = registrationSystem.getEnrollmentCount(course.getCode());
            counts.put(course.getType(), counts.get(course.getType()) + enrolled);
        }
        return Collections.unmodifiableMap(counts);
    }

    /**
     * Returns up to {@code limit} scheduled weekly time slots ordered chronologically by day of week
     * and start time, paired with their course titles and types for the Dashboard timetable card.
     *
     * @param limit maximum number of upcoming slots to return
     * @return ordered unmodifiable list of {@link UpcomingSlot} items
     */
    public List<UpcomingSlot> getUpcomingTimeSlots(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        Map<String, Course> coursesByCode = new HashMap<>();
        for (Course course : courseRepository.findAll()) {
            coursesByCode.put(course.getCode(), course);
        }

        List<TimeSlot> allSlots = new ArrayList<>(timeSlotRepository.findAll());
        allSlots.sort(Comparator
                .comparingInt((TimeSlot slot) -> slot.getDay().getValue())
                .thenComparing(TimeSlot::getStartTime)
                .thenComparing(TimeSlot::getCourseCode));

        List<UpcomingSlot> result = new ArrayList<>();
        for (TimeSlot slot : allSlots) {
            if (result.size() >= limit) {
                break;
            }
            Course course = coursesByCode.get(slot.getCourseCode());
            String title = course != null ? course.getTitle() : slot.getCourseCode();
            CourseType type = course != null ? course.getType() : CourseType.CORE;
            result.add(new UpcomingSlot(slot, title, type));
        }
        return Collections.unmodifiableList(result);
    }

    // --- Observer / Dashboard notifications ---

    public void addGradeListener(GradeListener listener) {
        Objects.requireNonNull(listener, "Listener must not be null.");
        registrationSystem.addListener(listener);
        gradeSystem.addListener(listener);
    }

    public void removeGradeListener(GradeListener listener) {
        registrationSystem.removeListener(listener);
        gradeSystem.removeListener(listener);
    }

    public List<String> getNotificationLog() {
        return SHARED_NOTIFIER.getNotifications();
    }

    public void clearNotificationLog() {
        SHARED_NOTIFIER.clearNotifications();
    }
}
