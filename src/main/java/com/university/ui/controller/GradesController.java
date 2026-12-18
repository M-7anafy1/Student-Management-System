package com.university.ui.controller;

import com.university.facade.UniversityFacade;
import com.university.model.Course;
import com.university.model.Grade;
import com.university.model.Student;
import com.university.strategy.GradingStrategy;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Controller for the Grades &amp; GPA screen ({@code grades.fxml}).
 * Displays all enrolled courses and recorded grades for a selected student, supports live switching
 * across grading strategies exposed by {@link UniversityFacade}, and validates grade entry/updates.
 * Contains zero business logic and delegates all score, grade label, and GPA calculations strictly
 * to {@link UniversityFacade}.
 * Design pattern: None (UI controller; Facade-only access).
 */
public class GradesController implements ScreenController {

    private static final String DASH = "\u2014";
    private static final String PENDING_RESULT = "Pending";

    @FXML
    private ComboBox<Student> studentComboBox;

    @FXML
    private Label gpaBadgeLabel;

    @FXML
    private ComboBox<GradingStrategy> strategyComboBox;

    @FXML
    private TableView<GradeRow> gradesTable;

    @FXML
    private TableColumn<GradeRow, String> codeColumn;

    @FXML
    private TableColumn<GradeRow, String> courseColumn;

    @FXML
    private TableColumn<GradeRow, Integer> creditsColumn;

    @FXML
    private TableColumn<GradeRow, String> assignmentsColumn;

    @FXML
    private TableColumn<GradeRow, String> midtermColumn;

    @FXML
    private TableColumn<GradeRow, String> finalExamColumn;

    @FXML
    private TableColumn<GradeRow, String> scoreColumn;

    @FXML
    private TableColumn<GradeRow, String> resultColumn;

    @FXML
    private Label selectedCourseLabel;

    @FXML
    private TextField assignmentsField;

    @FXML
    private TextField midtermField;

    @FXML
    private TextField finalExamField;

    @FXML
    private Button saveGradeButton;

    private final ObservableList<GradeRow> gradeRows = FXCollections.observableArrayList();
    private UniversityFacade facade;
    private GradeRow selectedRow;
    private boolean initializingControls;

    @FXML
    private void initialize() {
        configureSelectors();
        configureTable();
        clearFormSelection();
    }

    @Override
    public void setFacade(UniversityFacade facade) {
        this.facade = Objects.requireNonNull(facade, "UniversityFacade must not be null.");
        loadInitialData();
    }

    @FXML
    private void onSaveGrade() {
        if (facade == null) {
            return;
        }
        Student student = studentComboBox.getValue();
        if (student == null || selectedRow == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required",
                    "No Enrolled Course Selected",
                    "Please select a student and click an enrolled course row before saving grades.");
            return;
        }

        Double assignments = parseScore(assignmentsField.getText(), "Assignments");
        if (assignments == null) {
            return;
        }
        Double midterm = parseScore(midtermField.getText(), "Midterm");
        if (midterm == null) {
            return;
        }
        Double finalExam = parseScore(finalExamField.getText(), "Final Exam");
        if (finalExam == null) {
            return;
        }

        String courseCode = selectedRow.course().getCode();
        try {
            Grade saved = facade.recordGrade(student.getId(), courseCode, assignments, midterm, finalExam);
            double score = facade.calculateFinalScore(saved);
            String label = facade.calculateGradeLabel(saved);

            refreshStudentGrades(courseCode);
            showAlert(Alert.AlertType.INFORMATION, "Grade Saved",
                    "Assessment Scores Recorded",
                    String.format(Locale.US, "%s (%s) in %s: %.2f (%s).",
                            student.getName(), student.getId(), courseCode, score, label));
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Save Error",
                    "Could not record grade", extractMessage(ex));
        }
    }

    @FXML
    private void onClearForm() {
        clearFormSelection();
    }

    private void configureSelectors() {
        studentComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Student student) {
                return student == null ? "" : student.getId() + " \u2014 " + student.getName();
            }

            @Override
            public Student fromString(String value) {
                return null;
            }
        });
        studentComboBox.valueProperty().addListener((obs, oldStudent, newStudent) -> {
            if (!initializingControls) {
                clearFormSelection();
                refreshStudentGrades(null);
            }
        });

        strategyComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(GradingStrategy strategy) {
                return strategy == null ? "" : strategy.getStrategyName();
            }

            @Override
            public GradingStrategy fromString(String value) {
                return null;
            }
        });
        strategyComboBox.valueProperty().addListener((obs, oldStrat, newStrat) -> {
            if (!initializingControls && facade != null && newStrat != null) {
                try {
                    facade.setGradingStrategy(newStrat);
                    String keepCode = selectedRow != null ? selectedRow.course().getCode() : null;
                    refreshStudentGrades(keepCode);
                } catch (RuntimeException ex) {
                    showAlert(Alert.AlertType.ERROR, "Strategy Error",
                            "Unable to switch grading strategy", extractMessage(ex));
                }
            }
        });
    }

    private void configureTable() {
        gradesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Label placeholder = new Label("This student has no enrolled courses. Register courses first.");
        placeholder.getStyleClass().add("empty-state-label");
        placeholder.setWrapText(true);
        gradesTable.setPlaceholder(placeholder);

        codeColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().course().getCode()));
        courseColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().course().getTitle()));
        creditsColumn.setCellValueFactory(
                cell -> new SimpleIntegerProperty(cell.getValue().course().getCreditHours()).asObject());
        assignmentsColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().assignmentsText()));
        midtermColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().midtermText()));
        finalExamColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().finalExamText()));
        scoreColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().scoreText()));
        resultColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().resultLabel()));
        resultColumn.setCellFactory(col -> new ResultBadgeCell());

        gradesTable.setItems(gradeRows);
        gradesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                populateFormForRow(newVal);
            }
        });
    }

    private void loadInitialData() {
        if (facade == null) {
            return;
        }
        initializingControls = true;
        try {
            List<GradingStrategy> strategies = facade.getAvailableStrategies();
            strategyComboBox.setItems(FXCollections.observableArrayList(strategies));

            GradingStrategy activeStrategy = facade.getGradingStrategy();
            GradingStrategy matched = strategies.stream()
                    .filter(s -> s.getStrategyName().equals(activeStrategy.getStrategyName()))
                    .findFirst()
                    .orElse(activeStrategy);
            strategyComboBox.setValue(matched);

            List<Student> students = facade.getAllStudents();
            studentComboBox.setItems(FXCollections.observableArrayList(students));
            if (!students.isEmpty()) {
                studentComboBox.getSelectionModel().selectFirst();
            }
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Load Error",
                    "Could not initialize Grades screen", extractMessage(ex));
        } finally {
            initializingControls = false;
        }

        clearFormSelection();
        refreshStudentGrades(null);
    }

    private void refreshStudentGrades(String reselectCourseCode) {
        if (facade == null) {
            return;
        }
        Student student = studentComboBox.getValue();
        if (student == null) {
            gradeRows.clear();
            gpaBadgeLabel.setText("Weighted GPA (4.0): N/A");
            return;
        }

        try {
            List<Course> enrolled = facade.getEnrolledCourses(student.getId());
            ObservableList<GradeRow> updated = FXCollections.observableArrayList();
            for (Course course : enrolled) {
                Optional<Grade> gradeOpt = facade.getGrade(student.getId(), course.getCode());
                if (gradeOpt.isPresent()) {
                    Grade grade = gradeOpt.get();
                    double finalScore = facade.calculateFinalScore(grade);
                    String label = facade.calculateGradeLabel(grade);
                    updated.add(new GradeRow(
                            course,
                            grade,
                            formatNumber(grade.getAssignments()),
                            formatNumber(grade.getMidterm()),
                            formatNumber(grade.getFinalExam()),
                            formatNumber(finalScore),
                            label
                    ));
                } else {
                    updated.add(new GradeRow(course, null, DASH, DASH, DASH, DASH, PENDING_RESULT));
                }
            }
            gradeRows.setAll(updated);

            boolean hasGrades = !facade.getGradesByStudent(student.getId()).isEmpty();
            gpaBadgeLabel.setText(hasGrades
                    ? String.format(Locale.US, "Weighted GPA (4.0): %.2f", facade.calculateStudentGpa(student.getId()))
                    : "Weighted GPA (4.0): N/A");

            if (reselectCourseCode != null) {
                for (GradeRow row : gradeRows) {
                    if (row.course().getCode().equals(reselectCourseCode)) {
                        gradesTable.getSelectionModel().select(row);
                        break;
                    }
                }
            }
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Load Error",
                    "Could not load student grades", extractMessage(ex));
        }
    }

    private void populateFormForRow(GradeRow row) {
        selectedRow = row;
        Student student = studentComboBox.getValue();
        String studentPrefix = student != null ? student.getName() + " (" + student.getId() + ") — " : "";
        selectedCourseLabel.setText(studentPrefix + row.course().getCode() + " (" + row.course().getTitle() + ")");

        if (row.grade() != null) {
            assignmentsField.setText(formatNumber(row.grade().getAssignments()));
            midtermField.setText(formatNumber(row.grade().getMidterm()));
            finalExamField.setText(formatNumber(row.grade().getFinalExam()));
        } else {
            assignmentsField.clear();
            midtermField.clear();
            finalExamField.clear();
        }
        setFormEnabled(true);
    }

    private void clearFormSelection() {
        selectedRow = null;
        gradesTable.getSelectionModel().clearSelection();
        selectedCourseLabel.setText("Select an enrolled course to enter grades");
        assignmentsField.clear();
        midtermField.clear();
        finalExamField.clear();
        setFormEnabled(false);
    }

    private void setFormEnabled(boolean enabled) {
        assignmentsField.setDisable(!enabled);
        midtermField.setDisable(!enabled);
        finalExamField.setDisable(!enabled);
        saveGradeButton.setDisable(!enabled);
    }

    private Double parseScore(String rawText, String fieldLabel) {
        String text = rawText == null ? "" : rawText.trim();
        if (text.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error",
                    "Missing Score", fieldLabel + " score is required (0 to 100).");
            return null;
        }
        try {
            double value = Double.parseDouble(text);
            if (Double.isNaN(value) || Double.isInfinite(value) || value < 0.0 || value > 100.0) {
                showAlert(Alert.AlertType.WARNING, "Validation Error",
                        "Score Out of Range", fieldLabel + " score must be between 0.0 and 100.0.");
                return null;
            }
            return value;
        } catch (NumberFormatException ex) {
            showAlert(Alert.AlertType.WARNING, "Validation Error",
                    "Invalid Number", fieldLabel + " must be a valid number between 0.0 and 100.0.");
            return null;
        }
    }

    private static String formatNumber(double value) {
        return String.format(Locale.US, "%.1f", value);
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
     * Local display row pairing an enrolled {@link Course} with its optional {@link Grade}
     * and facade-computed score/result text.
     */
    private record GradeRow(
            Course course,
            Grade grade,
            String assignmentsText,
            String midtermText,
            String finalExamText,
            String scoreText,
            String resultLabel
    ) {
    }

    /**
     * Renders each grade result ({@code A/B/C/D/F}, {@code Pass/Fail}, or {@code Pending})
     * inside a styled colored pill badge.
     */
    private static final class ResultBadgeCell extends TableCell<GradeRow, String> {

        private final Label badge = new Label();

        private ResultBadgeCell() {
            badge.getStyleClass().add("type-pill");
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            badge.getStyleClass().removeAll(
                    "result-excellent", "result-good", "result-average", "result-fail", "result-pending");
            badge.setText(item);
            switch (item) {
                case "A", "Pass" -> badge.getStyleClass().add("result-excellent");
                case "B" -> badge.getStyleClass().add("result-good");
                case "C", "D" -> badge.getStyleClass().add("result-average");
                case "F", "Fail" -> badge.getStyleClass().add("result-fail");
                default -> badge.getStyleClass().add("result-pending");
            }
            setText(null);
            setGraphic(badge);
        }
    }
}
