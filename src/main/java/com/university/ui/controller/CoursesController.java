package com.university.ui.controller;

import com.university.facade.UniversityFacade;
import com.university.model.Course;
import com.university.model.CourseType;
import com.university.model.LabCourse;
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
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Controller for the Courses management screen ({@code courses.fxml}).
 * Provides full CRUD (add, edit, delete, and client-side search filtering) with dynamic Lab Hours
 * visibility and numeric/required-field validation.
 * Contains zero business logic and communicates exclusively through {@link UniversityFacade}.
 * Design pattern: None (UI controller; Facade-only access).
 */
public class CoursesController implements ScreenController {

    @FXML
    private Label totalCountLabel;

    @FXML
    private TextField searchField;

    @FXML
    private TableView<Course> coursesTable;

    @FXML
    private TableColumn<Course, String> codeColumn;

    @FXML
    private TableColumn<Course, String> titleColumn;

    @FXML
    private TableColumn<Course, Integer> creditsColumn;

    @FXML
    private TableColumn<Course, Integer> capacityColumn;

    @FXML
    private TableColumn<Course, CourseType> typeColumn;

    @FXML
    private TableColumn<Course, String> labHoursColumn;

    @FXML
    private Label formModeLabel;

    @FXML
    private TextField codeField;

    @FXML
    private TextField titleField;

    @FXML
    private TextField creditHoursField;

    @FXML
    private TextField capacityField;

    @FXML
    private ComboBox<CourseType> typeComboBox;

    @FXML
    private VBox labHoursContainer;

    @FXML
    private TextField labHoursField;

    @FXML
    private Button addButton;

    @FXML
    private Button updateButton;

    @FXML
    private Button deleteButton;

    private final ObservableList<Course> masterCourses = FXCollections.observableArrayList();
    private FilteredList<Course> filteredCourses;
    private UniversityFacade facade;
    private Course selectedCourse;

    @FXML
    private void initialize() {
        configureTable();
        configureForm();
        configureSearch();
        enterAddMode();
    }

    @Override
    public void setFacade(UniversityFacade facade) {
        this.facade = Objects.requireNonNull(facade, "UniversityFacade must not be null.");
        refreshCourses();
    }

    @FXML
    private void onAddCourse() {
        if (facade == null) {
            return;
        }
        ParsedCourseForm form = parseAndValidateForm();
        if (form == null) {
            return;
        }

        try {
            facade.addCourse(form.type(), form.code(), form.title(),
                    form.creditHours(), form.capacity(), form.labHours());
            refreshCourses();
            enterAddMode();
            showAlert(Alert.AlertType.INFORMATION, "Course Added",
                    "Course Record Created", "Course " + form.code() + " (" + form.title() + ") was added successfully.");
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Unable to Add Course",
                    "Could not save course record", extractMessage(ex));
        }
    }

    @FXML
    private void onUpdateCourse() {
        if (facade == null || selectedCourse == null) {
            return;
        }
        ParsedCourseForm form = parseAndValidateForm();
        if (form == null) {
            return;
        }

        String code = selectedCourse.getCode();
        try {
            facade.updateCourse(form.type(), code, form.title(),
                    form.creditHours(), form.capacity(), form.labHours());
            refreshCourses();
            enterAddMode();
            showAlert(Alert.AlertType.INFORMATION, "Course Updated",
                    "Course Record Updated", "Course " + code + " was updated successfully.");
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Unable to Update Course",
                    "Could not update course record", extractMessage(ex));
        }
    }

    @FXML
    private void onDeleteCourse() {
        if (facade == null || selectedCourse == null) {
            return;
        }
        String code = selectedCourse.getCode();
        String title = selectedCourse.getTitle();

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Course Deletion");
        confirm.setHeaderText("Delete course " + code + " (" + title + ")?");
        confirm.setContentText(
                "Deleting this course will permanently remove it and cascade-delete all associated "
                        + "enrollments, grades, and scheduled time slots. Do you want to continue?");

        Optional<ButtonType> choice = confirm.showAndWait();
        if (choice.isEmpty() || choice.get() != ButtonType.OK) {
            return;
        }

        try {
            boolean deleted = facade.deleteCourse(code);
            refreshCourses();
            enterAddMode();
            if (deleted) {
                showAlert(Alert.AlertType.INFORMATION, "Course Deleted",
                        "Course Record Removed", "Course " + code + " and related records were deleted.");
            }
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Unable to Delete Course",
                    "Could not delete course record", extractMessage(ex));
        }
    }

    @FXML
    private void onClearForm() {
        enterAddMode();
    }

    private void configureTable() {
        coursesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Label placeholder = new Label("No courses found.");
        placeholder.getStyleClass().add("empty-state-label");
        coursesTable.setPlaceholder(placeholder);

        codeColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getCode()));
        titleColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getTitle()));
        creditsColumn.setCellValueFactory(
                cell -> new SimpleIntegerProperty(cell.getValue().getCreditHours()).asObject());
        capacityColumn.setCellValueFactory(
                cell -> new SimpleIntegerProperty(cell.getValue().getCapacity()).asObject());
        typeColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getType()));
        typeColumn.setCellFactory(col -> new CourseTypeBadgeCell());
        labHoursColumn.setCellValueFactory(cell -> {
            Course c = cell.getValue();
            String value = (c instanceof LabCourse lab) ? lab.getLabHours() + " hrs" : "\u2014";
            return new SimpleStringProperty(value);
        });

        filteredCourses = new FilteredList<>(masterCourses, c -> true);
        coursesTable.setItems(filteredCourses);

        coursesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                enterEditMode(newVal);
            }
        });
    }

    private void configureForm() {
        typeComboBox.setItems(FXCollections.observableArrayList(CourseType.values()));
        typeComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(CourseType type) {
                return type == null ? "" : formatCourseType(type);
            }

            @Override
            public CourseType fromString(String value) {
                return null;
            }
        });
        typeComboBox.valueProperty().addListener((obs, oldType, newType) -> updateLabHoursVisibility(newType));
    }

    private void configureSearch() {
        searchField.textProperty().addListener((obs, oldText, newText) -> {
            String query = newText == null ? "" : newText.trim().toLowerCase(Locale.ROOT);
            filteredCourses.setPredicate(course -> {
                if (query.isEmpty()) {
                    return true;
                }
                return course.getCode().toLowerCase(Locale.ROOT).contains(query)
                        || course.getTitle().toLowerCase(Locale.ROOT).contains(query);
            });
        });
    }

    private void refreshCourses() {
        if (facade == null) {
            return;
        }
        try {
            masterCourses.setAll(facade.getAllCourses());
            int count = masterCourses.size();
            totalCountLabel.setText("Total: " + count + (count == 1 ? " course" : " courses"));
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Load Error",
                    "Could not load courses", extractMessage(ex));
        }
    }

    private void enterAddMode() {
        selectedCourse = null;
        coursesTable.getSelectionModel().clearSelection();

        formModeLabel.setText("Add New Course");
        formModeLabel.getStyleClass().remove("form-mode-editing");

        codeField.clear();
        codeField.setDisable(false);
        titleField.clear();
        creditHoursField.clear();
        capacityField.clear();
        typeComboBox.setValue(CourseType.CORE);
        labHoursField.clear();
        updateLabHoursVisibility(CourseType.CORE);

        addButton.setDisable(false);
        updateButton.setDisable(true);
        deleteButton.setDisable(true);
    }

    private void enterEditMode(Course course) {
        selectedCourse = course;

        formModeLabel.setText("Editing Course: " + course.getCode());
        if (!formModeLabel.getStyleClass().contains("form-mode-editing")) {
            formModeLabel.getStyleClass().add("form-mode-editing");
        }

        codeField.setText(course.getCode());
        codeField.setDisable(true);
        titleField.setText(course.getTitle());
        creditHoursField.setText(String.valueOf(course.getCreditHours()));
        capacityField.setText(String.valueOf(course.getCapacity()));
        typeComboBox.setValue(course.getType());
        if (course instanceof LabCourse lab) {
            labHoursField.setText(String.valueOf(lab.getLabHours()));
        } else {
            labHoursField.clear();
        }
        updateLabHoursVisibility(course.getType());

        addButton.setDisable(true);
        updateButton.setDisable(false);
        deleteButton.setDisable(false);
    }

    private void updateLabHoursVisibility(CourseType type) {
        boolean isLab = type == CourseType.LAB;
        labHoursContainer.setVisible(isLab);
        labHoursContainer.setManaged(isLab);
        if (!isLab) {
            labHoursField.clear();
        }
    }

    private ParsedCourseForm parseAndValidateForm() {
        String code = codeField.getText() == null ? "" : codeField.getText().trim();
        if (code.isEmpty()) {
            showValidationWarning("Course code is required.");
            return null;
        }

        String title = titleField.getText() == null ? "" : titleField.getText().trim();
        if (title.isEmpty()) {
            showValidationWarning("Course title is required.");
            return null;
        }

        Integer creditHours = parsePositiveInt(creditHoursField.getText(), "Credit hours");
        if (creditHours == null) {
            return null;
        }

        Integer capacity = parsePositiveInt(capacityField.getText(), "Capacity");
        if (capacity == null) {
            return null;
        }

        CourseType type = typeComboBox.getValue();
        if (type == null) {
            showValidationWarning("Please select a course type.");
            return null;
        }

        int labHours = 0;
        if (type == CourseType.LAB) {
            Integer parsedLab = parsePositiveInt(labHoursField.getText(), "Lab hours");
            if (parsedLab == null) {
                return null;
            }
            labHours = parsedLab;
        }

        return new ParsedCourseForm(code, title, creditHours, capacity, type, labHours);
    }

    private Integer parsePositiveInt(String rawText, String fieldLabel) {
        String text = rawText == null ? "" : rawText.trim();
        if (text.isEmpty()) {
            showValidationWarning(fieldLabel + " is required.");
            return null;
        }
        try {
            int value = Integer.parseInt(text);
            if (value <= 0) {
                showValidationWarning(fieldLabel + " must be a positive whole number greater than 0.");
                return null;
            }
            return value;
        } catch (NumberFormatException ex) {
            showValidationWarning(fieldLabel + " must be a valid positive whole number.");
            return null;
        }
    }

    private void showValidationWarning(String message) {
        showAlert(Alert.AlertType.WARNING, "Validation Error", "Invalid Course Input", message);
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

    private record ParsedCourseForm(
            String code,
            String title,
            int creditHours,
            int capacity,
            CourseType type,
            int labHours
    ) {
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
