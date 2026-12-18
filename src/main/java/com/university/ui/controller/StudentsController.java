package com.university.ui.controller;

import com.university.facade.UniversityFacade;
import com.university.model.GraduateStudent;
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
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Controller for the Students management screen ({@code students.fxml}).
 * Provides full CRUD (add, edit, delete, and client-side search filtering) with dynamic Graduate
 * thesis topic visibility and input validation.
 * Contains zero business logic and communicates exclusively through {@link UniversityFacade}.
 * Design pattern: None (UI controller; Facade-only access).
 */
public class StudentsController implements ScreenController {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    @FXML
    private Label totalCountLabel;

    @FXML
    private TextField searchField;

    @FXML
    private TableView<Student> studentsTable;

    @FXML
    private TableColumn<Student, String> idColumn;

    @FXML
    private TableColumn<Student, String> nameColumn;

    @FXML
    private TableColumn<Student, String> emailColumn;

    @FXML
    private TableColumn<Student, StudentType> typeColumn;

    @FXML
    private TableColumn<Student, Integer> maxCreditsColumn;

    @FXML
    private TableColumn<Student, String> thesisTopicColumn;

    @FXML
    private Label formModeLabel;

    @FXML
    private TextField idField;

    @FXML
    private TextField nameField;

    @FXML
    private TextField emailField;

    @FXML
    private ComboBox<StudentType> typeComboBox;

    @FXML
    private VBox thesisTopicContainer;

    @FXML
    private TextField thesisTopicField;

    @FXML
    private Button addButton;

    @FXML
    private Button updateButton;

    @FXML
    private Button deleteButton;

    private final ObservableList<Student> masterStudents = FXCollections.observableArrayList();
    private FilteredList<Student> filteredStudents;
    private UniversityFacade facade;
    private Student selectedStudent;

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
        refreshStudents();
    }

    @FXML
    private void onAddStudent() {
        if (facade == null) {
            return;
        }
        String validationError = validateFormInputs();
        if (validationError != null) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Invalid Student Input", validationError);
            return;
        }

        String id = idField.getText().trim();
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        StudentType type = typeComboBox.getValue();
        String thesis = type == StudentType.GRADUATE ? thesisTopicField.getText().trim() : null;

        try {
            facade.addStudent(type, id, name, email, thesis);
            refreshStudents();
            enterAddMode();
            showAlert(Alert.AlertType.INFORMATION, "Student Added",
                    "Student Record Created", "Student " + id + " (" + name + ") was added successfully.");
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Unable to Add Student",
                    "Could not save student record", extractMessage(ex));
        }
    }

    @FXML
    private void onUpdateStudent() {
        if (facade == null || selectedStudent == null) {
            return;
        }
        String validationError = validateFormInputs();
        if (validationError != null) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Invalid Student Input", validationError);
            return;
        }

        String id = selectedStudent.getId();
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        StudentType type = typeComboBox.getValue();
        String thesis = type == StudentType.GRADUATE ? thesisTopicField.getText().trim() : null;

        try {
            facade.updateStudent(type, id, name, email, thesis);
            refreshStudents();
            enterAddMode();
            showAlert(Alert.AlertType.INFORMATION, "Student Updated",
                    "Student Record Updated", "Student " + id + " was updated successfully.");
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Unable to Update Student",
                    "Could not update student record", extractMessage(ex));
        }
    }

    @FXML
    private void onDeleteStudent() {
        if (facade == null || selectedStudent == null) {
            return;
        }
        String id = selectedStudent.getId();
        String name = selectedStudent.getName();

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Student Deletion");
        confirm.setHeaderText("Delete student " + id + " (" + name + ")?");
        confirm.setContentText(
                "Deleting this student will permanently remove their record and cascade-delete all associated "
                        + "enrollments and grades. Do you want to continue?");

        Optional<ButtonType> choice = confirm.showAndWait();
        if (choice.isEmpty() || choice.get() != ButtonType.OK) {
            return;
        }

        try {
            boolean deleted = facade.deleteStudent(id);
            refreshStudents();
            enterAddMode();
            if (deleted) {
                showAlert(Alert.AlertType.INFORMATION, "Student Deleted",
                        "Student Record Removed", "Student " + id + " and related records were deleted.");
            }
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Unable to Delete Student",
                    "Could not delete student record", extractMessage(ex));
        }
    }

    @FXML
    private void onClearForm() {
        enterAddMode();
    }

    private void configureTable() {
        studentsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Label placeholder = new Label("No students found.");
        placeholder.getStyleClass().add("empty-state-label");
        studentsTable.setPlaceholder(placeholder);

        idColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getId()));
        nameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));
        emailColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getEmail()));
        typeColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getType()));
        typeColumn.setCellFactory(col -> new StudentTypeBadgeCell());
        maxCreditsColumn.setCellValueFactory(
                cell -> new SimpleIntegerProperty(cell.getValue().getMaxCredits()).asObject());
        thesisTopicColumn.setCellValueFactory(cell -> {
            Student s = cell.getValue();
            String topic = (s instanceof GraduateStudent grad) ? grad.getThesisTopic() : "\u2014";
            return new SimpleStringProperty(topic);
        });

        filteredStudents = new FilteredList<>(masterStudents, s -> true);
        studentsTable.setItems(filteredStudents);

        studentsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                enterEditMode(newVal);
            }
        });
    }

    private void configureForm() {
        typeComboBox.setItems(FXCollections.observableArrayList(StudentType.values()));
        typeComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(StudentType type) {
                return type == null ? "" : formatStudentType(type);
            }

            @Override
            public StudentType fromString(String value) {
                return null;
            }
        });
        typeComboBox.valueProperty().addListener((obs, oldType, newType) -> updateThesisVisibility(newType));
    }

    private void configureSearch() {
        searchField.textProperty().addListener((obs, oldText, newText) -> {
            String query = newText == null ? "" : newText.trim().toLowerCase(Locale.ROOT);
            filteredStudents.setPredicate(student -> {
                if (query.isEmpty()) {
                    return true;
                }
                return student.getId().toLowerCase(Locale.ROOT).contains(query)
                        || student.getName().toLowerCase(Locale.ROOT).contains(query)
                        || student.getEmail().toLowerCase(Locale.ROOT).contains(query);
            });
        });
    }

    private void refreshStudents() {
        if (facade == null) {
            return;
        }
        try {
            masterStudents.setAll(facade.getAllStudents());
            int count = masterStudents.size();
            totalCountLabel.setText("Total: " + count + (count == 1 ? " student" : " students"));
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Load Error",
                    "Could not load students", extractMessage(ex));
        }
    }

    private void enterAddMode() {
        selectedStudent = null;
        studentsTable.getSelectionModel().clearSelection();

        formModeLabel.setText("Add New Student");
        formModeLabel.getStyleClass().remove("form-mode-editing");

        idField.clear();
        idField.setDisable(false);
        nameField.clear();
        emailField.clear();
        typeComboBox.setValue(StudentType.UNDERGRADUATE);
        thesisTopicField.clear();
        updateThesisVisibility(StudentType.UNDERGRADUATE);

        addButton.setDisable(false);
        updateButton.setDisable(true);
        deleteButton.setDisable(true);
    }

    private void enterEditMode(Student student) {
        selectedStudent = student;

        formModeLabel.setText("Editing Student: " + student.getId());
        if (!formModeLabel.getStyleClass().contains("form-mode-editing")) {
            formModeLabel.getStyleClass().add("form-mode-editing");
        }

        idField.setText(student.getId());
        idField.setDisable(true);
        nameField.setText(student.getName());
        emailField.setText(student.getEmail());
        typeComboBox.setValue(student.getType());
        if (student instanceof GraduateStudent grad) {
            thesisTopicField.setText(grad.getThesisTopic());
        } else {
            thesisTopicField.clear();
        }
        updateThesisVisibility(student.getType());

        addButton.setDisable(true);
        updateButton.setDisable(false);
        deleteButton.setDisable(false);
    }

    private void updateThesisVisibility(StudentType type) {
        boolean isGraduate = type == StudentType.GRADUATE;
        thesisTopicContainer.setVisible(isGraduate);
        thesisTopicContainer.setManaged(isGraduate);
        if (!isGraduate) {
            thesisTopicField.clear();
        }
    }

    private String validateFormInputs() {
        String id = idField.getText() == null ? "" : idField.getText().trim();
        if (id.isEmpty()) {
            return "Student ID is required.";
        }
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        if (name.isEmpty()) {
            return "Full name is required.";
        }
        String email = emailField.getText() == null ? "" : emailField.getText().trim();
        if (email.isEmpty() || !EMAIL_PATTERN.matcher(email).matches()) {
            return "Please enter a valid email address (e.g. student@university.edu).";
        }
        StudentType type = typeComboBox.getValue();
        if (type == null) {
            return "Please select a student type.";
        }
        if (type == StudentType.GRADUATE) {
            String thesis = thesisTopicField.getText() == null ? "" : thesisTopicField.getText().trim();
            if (thesis.isEmpty()) {
                return "Thesis topic is required for graduate students.";
            }
        }
        return null;
    }

    private static String formatStudentType(StudentType type) {
        return switch (type) {
            case UNDERGRADUATE -> "Undergraduate";
            case GRADUATE -> "Graduate";
            case PART_TIME -> "Part-Time";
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
     * Renders each {@link StudentType} value inside a styled colored pill badge.
     */
    private static final class StudentTypeBadgeCell extends TableCell<Student, StudentType> {

        private final Label badge = new Label();

        private StudentTypeBadgeCell() {
            badge.getStyleClass().add("type-pill");
        }

        @Override
        protected void updateItem(StudentType item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            badge.getStyleClass().removeAll("badge-undergrad", "badge-grad", "badge-parttime");
            badge.setText(formatStudentType(item));
            switch (item) {
                case UNDERGRADUATE -> badge.getStyleClass().add("badge-undergrad");
                case GRADUATE -> badge.getStyleClass().add("badge-grad");
                case PART_TIME -> badge.getStyleClass().add("badge-parttime");
            }
            setText(null);
            setGraphic(badge);
        }
    }
}
