package com.university.singleton;

import com.university.model.Course;
import com.university.model.Student;
import com.university.model.TimeSlot;
import com.university.observer.AcademicEventPublisher;
import com.university.observer.CourseDroppedEvent;
import com.university.observer.GradeListener;
import com.university.observer.RegistrationEvent;
import com.university.repository.CourseRepository;
import com.university.repository.EnrollmentRepository;
import com.university.repository.GradeRepository;
import com.university.repository.StudentRepository;
import com.university.repository.TimeSlotRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Thread-safe Singleton managing course registrations, drops, business rule validation
 * (duplicate enrollment, course capacity, credit limits, and timetable conflicts), and enrollment queries.
 * Design pattern: Singleton pattern (thread-safe via {@code volatile} double-checked locking).
 */
public final class CourseRegistrationSystem {

    private static volatile CourseRegistrationSystem instance;

    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final GradeRepository gradeRepository;
    private final AcademicEventPublisher eventPublisher;

    private CourseRegistrationSystem() {
        this.studentRepository = new StudentRepository();
        this.courseRepository = new CourseRepository();
        this.enrollmentRepository = new EnrollmentRepository();
        this.timeSlotRepository = new TimeSlotRepository();
        this.gradeRepository = new GradeRepository();
        this.eventPublisher = new AcademicEventPublisher();
    }

    /**
     * Returns the single shared instance of {@link CourseRegistrationSystem}.
     *
     * @return singleton instance
     */
    public static CourseRegistrationSystem getInstance() {
        CourseRegistrationSystem local = instance;
        if (local == null) {
            synchronized (CourseRegistrationSystem.class) {
                local = instance;
                if (local == null) {
                    local = new CourseRegistrationSystem();
                    instance = local;
                }
            }
        }
        return local;
    }

    /**
     * Registers a student in a course after validating existence and all four business rules:
     * duplicate enrollment, course capacity, student term credit limit, and timetable conflicts.
     *
     * @param studentId  student identifier
     * @param courseCode course code
     * @throws IllegalArgumentException if student or course does not exist or IDs are blank
     * @throws IllegalStateException    if any registration business rule is violated
     */
    public synchronized void registerStudent(String studentId, String courseCode) {
        String sId = requireNonBlank(studentId, "Student ID");
        String cCode = requireNonBlank(courseCode, "Course code");

        Student student = studentRepository.findById(sId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found: " + sId));
        Course course = courseRepository.findByCode(cCode)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + cCode));

        // 1. Duplicate enrollment check
        if (enrollmentRepository.isEnrolled(sId, cCode)) {
            throw new IllegalStateException(
                    "Duplicate enrollment: student " + sId + " is already enrolled in " + cCode + ".");
        }

        // 2. Course capacity check
        int enrolledCount = enrollmentRepository.countByCourse(cCode);
        if (enrolledCount >= course.getCapacity()) {
            throw new IllegalStateException(
                    "Course full: " + cCode + " has reached its maximum capacity of " + course.getCapacity() + ".");
        }

        // 3. Credit limit check (Undergraduate 18, Graduate 12, Part-time 6)
        int currentCredits = getCurrentCredits(sId);
        int projectedCredits = currentCredits + course.getCreditHours();
        if (projectedCredits > student.getMaxCredits()) {
            throw new IllegalStateException(String.format(
                    "Credit limit exceeded: adding %s (%d credits) would total %d credits, exceeding max %d for %s.",
                    cCode, course.getCreditHours(), projectedCredits, student.getMaxCredits(), student.getType()));
        }

        // 4. Timetable conflict check (same day + overlapping interval)
        List<TimeSlot> targetSlots = timeSlotRepository.findByCourse(cCode);
        List<TimeSlot> existingSlots = getStudentTimetable(sId);
        for (TimeSlot target : targetSlots) {
            for (TimeSlot existing : existingSlots) {
                if (target.overlapsWith(existing)) {
                    throw new IllegalStateException(String.format(
                            "Timetable conflict: %s (%s %s-%s) overlaps with enrolled course %s (%s %s-%s).",
                            cCode, target.getDay(), target.getStartTime(), target.getEndTime(),
                            existing.getCourseCode(), existing.getDay(), existing.getStartTime(), existing.getEndTime()));
                }
            }
        }

        enrollmentRepository.enroll(sId, cCode);
        eventPublisher.notifyCourseRegistered(RegistrationEvent.of(sId, cCode));
    }

    /**
     * Drops a student from an enrolled course. Any grade previously recorded for that
     * {@code (studentId, courseCode)} pair is also removed so GPA calculations remain consistent.
     *
     * @param studentId  student identifier
     * @param courseCode course code
     * @throws IllegalArgumentException if IDs are blank
     * @throws IllegalStateException    if the student is not currently enrolled in the course
     */
    public synchronized void dropCourse(String studentId, String courseCode) {
        String sId = requireNonBlank(studentId, "Student ID");
        String cCode = requireNonBlank(courseCode, "Course code");

        if (!enrollmentRepository.isEnrolled(sId, cCode)) {
            throw new IllegalStateException(
                    "Cannot drop course: student " + sId + " is not enrolled in " + cCode + ".");
        }

        enrollmentRepository.drop(sId, cCode);
        // Remove any grade tied to the dropped enrollment to keep student GPA consistent.
        gradeRepository.delete(sId, cCode);
        eventPublisher.notifyCourseDropped(CourseDroppedEvent.of(sId, cCode));
    }

    public boolean isEnrolled(String studentId, String courseCode) {
        return enrollmentRepository.isEnrolled(
                requireNonBlank(studentId, "Student ID"),
                requireNonBlank(courseCode, "Course code"));
    }

    public List<Course> getEnrolledCourses(String studentId) {
        String sId = requireNonBlank(studentId, "Student ID");
        List<String> codes = enrollmentRepository.findCourseCodesByStudent(sId);
        List<Course> courses = new ArrayList<>();
        for (String code : codes) {
            courseRepository.findByCode(code).ifPresent(courses::add);
        }
        return courses;
    }

    public List<Student> getEnrolledStudents(String courseCode) {
        String cCode = requireNonBlank(courseCode, "Course code");
        List<String> studentIds = enrollmentRepository.findStudentIdsByCourse(cCode);
        List<Student> students = new ArrayList<>();
        for (String id : studentIds) {
            studentRepository.findById(id).ifPresent(students::add);
        }
        return students;
    }

    public int getEnrollmentCount(String courseCode) {
        return enrollmentRepository.countByCourse(requireNonBlank(courseCode, "Course code"));
    }

    public int getTotalEnrollmentsCount() {
        return enrollmentRepository.findAll().size();
    }

    public int getCurrentCredits(String studentId) {
        int total = 0;
        for (Course course : getEnrolledCourses(studentId)) {
            total += course.getCreditHours();
        }
        return total;
    }

    public List<TimeSlot> getStudentTimetable(String studentId) {
        String sId = requireNonBlank(studentId, "Student ID");
        List<String> codes = enrollmentRepository.findCourseCodesByStudent(sId);
        List<TimeSlot> slots = new ArrayList<>();
        for (String code : codes) {
            slots.addAll(timeSlotRepository.findByCourse(code));
        }
        return slots;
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

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }
}
