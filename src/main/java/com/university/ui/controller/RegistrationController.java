package com.university.ui.controller;

import com.university.facade.UniversityFacade;
import com.university.model.Course;
import com.university.model.CourseType;
import com.university.model.Student;
import com.university.model.StudentType;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Controller for the Course Registration screen ({@code registration.fxml}).
 * Allows selecting a student, viewing credit load vs. maximum allowed credits, enrolling in
 * available courses, and dropping existing enrollments with confirmation.
 * Contains zero business logic and communicates exclusively through {@link UniversityFacade}.
 * Design pattern: None (UI controller; Facade-only access).
 */
public class RegistrationController implements ScreenController {

    @FXML
    private ComboBox<Student> studentComboBox;

    @FXML
    private Label studentTypeBadge;

    @FXML
    private Label creditSummaryLabel;

    @FXML
    private TextField courseSearchField;

    @FXML
    private TableView<Course> availableCoursesTable;

    @FXML
    private TableColumn<Course, String> availCodeColumn;

    @FXML
    private TableColumn<Course, String> availTitleColumn;

    @FXML
    private TableColumn<Course, Integer> availCreditsColumn;

    @FXML
    private TableColumn<Course, String> availSeatsColumn;

    @FXML
    private TableColumn<Course, CourseType> availTypeColumn;

    @FXML
    private Button enrollButton;

    @FXML
    private Label enrolledCountLabel;

    @FXML
    private TableView<Course> enrolledCoursesTable;

    @FXML
    private TableColumn<Course, String> enrolledCodeColumn;

    @FXML
    private TableColumn<Course, String> enrolledTitleColumn;

    @FXML
    private TableColumn<Course, Integer> enrolledCreditsColumn;

    @FXML
    private TableColumn<Course, CourseType> enrolledTypeColumn;

    @FXML
    private Button dropButton;

    private final ObservableList<Course> masterAvailableCourses = FXCollections.observableArrayList();
    private final ObservableList<Course> enrolledCourses = FXCollections.observableArrayList();
    private final Map<String, Integer> enrollmentCountsByCourse = new HashMap<>();

    private FilteredList<Course> filteredAvailableCourses;
    private UniversityFacade facade;

    @FXML
    private void initialize() {
        configureStudentSelector();
        configureAvailableCoursesTable();
        configureEnrolledCoursesTable();
        configureSearch();
        updateActionButtonStates();
    }

    @Override
    public void setFacade(UniversityFacade facade) {
        this.facade = Objects.requireNonNull(facade, "UniversityFacade must not be null.");
        loadStudentsAndCourses();
    }

    @FXML
    private void onEnrollSelected() {
        if (facade == null) {
            return;
        }
        Student student = studentComboBox.getValue();
        Course course = availableCoursesTable.getSelectionModel().getSelectedItem();
        if (student == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required",
                    "No Student Selected", "Please select a student before enrolling in a course.");
            return;
        }
        if (course == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required",
                    "No Course Selected", "Please select a course from Available Courses to enroll.");
            return;
        }

        try {
            facade.registerStudent(student.getId(), course.getCode());
            refreshEnrollmentData();
            showAlert(Alert.AlertType.INFORMATION, "Enrollment Successful",
                    "Course Registered",
                    student.getName() + " (" + student.getId() + ") has been enrolled in "
                            + course.getCode() + " (" + course.getTitle() + ").");
        } catch (IllegalStateException ex) {
            // Display exact business rule rejection (duplicate, course full, credit limit, or timetable conflict).
            showAlert(Alert.AlertType.WARNING, "Registration Rejected",
                    "Cannot enroll " + student.getId() + " in " + course.getCode(),
                    extractMessage(ex));
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Registration Error",
                    "Unable to complete course registration", extractMessage(ex));
        }
    }

    @FXML
    private void onDropSelected() {
        if (facade == null) {
            return;
        }
        Student student = studentComboBox.getValue();
        Course course = enrolledCoursesTable.getSelectionModel().getSelectedItem();
        if (student == null || course == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required",
                    "No Enrollment Selected", "Please select an enrolled course to drop.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Course Drop");
        confirm.setHeaderText("Drop " + course.getCode() + " (" + course.getTitle() + ")?");
        confirm.setContentText(
                "Dropping this course will remove " + student.getName() + "'s enrollment and any "
                        + "recorded grade associated with it. Do you want to continue?");

        Optional<ButtonType> choice = confirm.showAndWait();
        if (choice.isEmpty() || choice.get() != ButtonType.OK) {
            return;
        }

        try {
            facade.dropCourse(student.getId(), course.getCode());
            refreshEnrollmentData();
            showAlert(Alert.AlertType.INFORMATION, "Course Dropped",
                    "Enrollment Removed",
                    student.getName() + " (" + student.getId() + ") dropped " + course.getCode() + ".");
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Drop Error",
                    "Unable to drop course", extractMessage(ex));
        }
    }

    private void configureStudentSelector() {
        studentComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Student student) {
                if (student == null) {
                    return "";
                }
                return student.getId() + " \u2014 " + student.getName()
                        + " (" + formatStudentType(student.getType()) + ")";
            }

            @Override
            public Student fromString(String value) {
                return null;
            }
        });
        studentComboBox.valueProperty().addListener((obs, oldStudent, newStudent) -> {
            refreshSelectedStudentView();
            updateActionButtonStates();
        });
    }

    private void configureAvailableCoursesTable() {
        availableCoursesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Label placeholder = new Label("No available courses found.");
        placeholder.getStyleClass().add("empty-state-label");
        availableCoursesTable.setPlaceholder(placeholder);

        availCodeColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getCode()));
        availTitleColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getTitle()));
        availCreditsColumn.setCellValueFactory(
                cell -> new SimpleIntegerProperty(cell.getValue().getCreditHours()).asObject());
        availSeatsColumn.setCellValueFactory(cell -> {
            Course c = cell.getValue();
            int enrolled = enrollmentCountsByCourse.getOrDefault(c.getCode(), 0);
            return new SimpleStringProperty(enrolled + "/" + c.getCapacity());
        });
        availTypeColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getType()));
        availTypeColumn.setCellFactory(col -> new CourseTypeBadgeCell());

        filteredAvailableCourses = new FilteredList<>(masterAvailableCourses, c -> true);
        availableCoursesTable.setItems(filteredAvailableCourses);

        availableCoursesTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldVal, newVal) -> updateActionButtonStates());
    }

    private void configureEnrolledCoursesTable() {
        enrolledCoursesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Label placeholder = new Label("No courses enrolled yet for this student.");
        placeholder.getStyleClass().add("empty-state-label");
        enrolledCoursesTable.setPlaceholder(placeholder);

        enrolledCodeColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getCode()));
        enrolledTitleColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getTitle()));
        enrolledCreditsColumn.setCellValueFactory(
                cell -> new SimpleIntegerProperty(cell.getValue().getCreditHours()).asObject());
        enrolledTypeColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getType()));
        enrolledTypeColumn.setCellFactory(col -> new CourseTypeBadgeCell());

        enrolledCoursesTable.setItems(enrolledCourses);
        enrolledCoursesTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldVal, newVal) -> updateActionButtonStates());
    }

    private void configureSearch() {
        courseSearchField.textProperty().addListener((obs, oldText, newText) -> {
            String query = newText == null ? "" : newText.trim().toLowerCase(Locale.ROOT);
            filteredAvailableCourses.setPredicate(course -> {
                if (query.isEmpty()) {
                    return true;
                }
                return course.getCode().toLowerCase(Locale.ROOT).contains(query)
                        || course.getTitle().toLowerCase(Locale.ROOT).contains(query);
            });
        });
    }

    private void loadStudentsAndCourses() {
        if (facade == null) {
            return;
        }
        try {
            List<Student> students = facade.getAllStudents();
            studentComboBox.setItems(FXCollections.observableArrayList(students));
            refreshCoursesAndSeats();
            if (!students.isEmpty()) {
                studentComboBox.getSelectionModel().selectFirst();
            } else {
                refreshSelectedStudentView();
            }
            updateActionButtonStates();
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Load Error",
                    "Could not load registration data", extractMessage(ex));
        }
    }

    private void refreshEnrollmentData() {
        if (facade == null) {
            return;
        }
        try {
            refreshCoursesAndSeats();
            refreshSelectedStudentView();
            updateActionButtonStates();
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Refresh Error",
                    "Could not refresh enrollment data", extractMessage(ex));
        }
    }

    private void refreshCoursesAndSeats() {
        List<Course> courses = facade.getAllCourses();
        enrollmentCountsByCourse.clear();
        for (Course course : courses) {
            enrollmentCountsByCourse.put(course.getCode(), facade.getCourseEnrollmentCount(course.getCode()));
        }
        masterAvailableCourses.setAll(courses);
        availableCoursesTable.refresh();
    }

    private void refreshSelectedStudentView() {
        Student student = studentComboBox.getValue();
        if (facade == null || student == null) {
            enrolledCourses.clear();
            enrolledCountLabel.setText("0 enrolled");
            creditSummaryLabel.setText("Credits: 0 / 0");
            studentTypeBadge.setVisible(false);
            studentTypeBadge.setManaged(false);
            return;
        }

        List<Course> enrolled = facade.getEnrolledCourses(student.getId());
        enrolledCourses.setAll(enrolled);
        enrolledCountLabel.setText(enrolled.size() + " enrolled");

        int currentCredits = facade.getStudentCurrentCredits(student.getId());
        creditSummaryLabel.setText("Credits: " + currentCredits + " / " + student.getMaxCredits());

        updateStudentTypeBadge(student.getType());
    }

    private void updateStudentTypeBadge(StudentType type) {
        studentTypeBadge.getStyleClass().removeAll("badge-undergrad", "badge-grad", "badge-parttime");
        studentTypeBadge.setText(formatStudentType(type));
        switch (type) {
            case UNDERGRADUATE -> studentTypeBadge.getStyleClass().add("badge-undergrad");
            case GRADUATE -> studentTypeBadge.getStyleClass().add("badge-grad");
            case PART_TIME -> studentTypeBadge.getStyleClass().add("badge-parttime");
        }
        studentTypeBadge.setVisible(true);
        studentTypeBadge.setManaged(true);
    }

    private void updateActionButtonStates() {
        boolean hasStudent = studentComboBox.getValue() != null;
        boolean hasAvailableSelection = availableCoursesTable.getSelectionModel().getSelectedItem() != null;
        boolean hasEnrolledSelection = enrolledCoursesTable.getSelectionModel().getSelectedItem() != null;

        enrollButton.setDisable(!hasStudent || !hasAvailableSelection);
        dropButton.setDisable(!hasStudent || !hasEnrolledSelection);
    }

    private static String formatStudentType(StudentType type) {
        return switch (type) {
            case UNDERGRADUATE -> "Undergraduate";
            case GRADUATE -> "Graduate";
            case PART_TIME -> "Part-Time";
        };
    }

    private static String formatCourseType(CourseType type) {
        return switch (type) {
            case CORE -> "Core";
            case ELECTIVE -> "Elective";
            case LAB -> "Lab";
        };
    }

    private static String extractMessage(RuntimeException ex) {
        return ex.getMessage() != null && !ex.getMessage().isBlank()
                ? ex.getMessage()
                : ex.getClass().getSimpleName();
    }

    private static void showAlert(Alert.AlertType type, String title, String header, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    /**
     * Renders each {@link CourseType} value inside a styled pill badge matching the Dashboard Donut colors.
     */
    private static final class CourseTypeBadgeCell extends TableCell<Course, CourseType> {

        private final Label badge = new Label();

        private CourseTypeBadgeCell() {
            badge.getStyleClass().add("type-pill");
        }

        @Override
        protected void updateItem(CourseType item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            badge.getStyleClass().removeAll("badge-core", "badge-elective", "badge-lab");
            badge.setText(formatCourseType(item));
            switch (item) {
                case CORE -> badge.getStyleClass().add("badge-core");
                case ELECTIVE -> badge.getStyleClass().add("badge-elective");
                case LAB -> badge.getStyleClass().add("badge-lab");
            }
            setText(null);
            setGraphic(badge);
        }
    }
}
