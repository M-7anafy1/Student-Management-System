package com.university.ui.controller;

import com.university.facade.UniversityFacade;
import com.university.model.Course;
import com.university.model.CourseType;
import com.university.model.Student;
import com.university.model.TimeSlot;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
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

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Controller for the Weekly Timetable screen ({@code timetable.fxml}).
 * Shows a selected student's chronologically ordered weekly schedule and lets users add or delete
 * course time slots, refreshing both views immediately.
 * Contains zero business logic and communicates exclusively through {@link UniversityFacade}.
 * Design pattern: None (UI controller; Facade-only access).
 */
public class TimetableController implements ScreenController {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    @FXML
    private ComboBox<Student> studentComboBox;

    @FXML
    private Label summaryLabel;

    @FXML
    private TableView<ScheduleRow> timetableTable;

    @FXML
    private TableColumn<ScheduleRow, String> dayColumn;

    @FXML
    private TableColumn<ScheduleRow, String> timeColumn;

    @FXML
    private TableColumn<ScheduleRow, String> codeColumn;

    @FXML
    private TableColumn<ScheduleRow, String> titleColumn;

    @FXML
    private TableColumn<ScheduleRow, CourseType> typeColumn;

    @FXML
    private ComboBox<Course> courseComboBox;

    @FXML
    private TableView<TimeSlot> slotsTable;

    @FXML
    private TableColumn<TimeSlot, String> slotDayColumn;

    @FXML
    private TableColumn<TimeSlot, String> slotStartColumn;

    @FXML
    private TableColumn<TimeSlot, String> slotEndColumn;

    @FXML
    private ComboBox<DayOfWeek> dayComboBox;

    @FXML
    private TextField startTimeField;

    @FXML
    private TextField endTimeField;

    @FXML
    private Button addSlotButton;

    @FXML
    private Button deleteSlotButton;

    private final ObservableList<ScheduleRow> scheduleRows = FXCollections.observableArrayList();
    private final ObservableList<TimeSlot> courseSlots = FXCollections.observableArrayList();
    private UniversityFacade facade;

    @FXML
    private void initialize() {
        configureSelectors();
        configureScheduleTable();
        configureSlotsTable();
        updateButtonStates();
    }

    @Override
    public void setFacade(UniversityFacade facade) {
        this.facade = Objects.requireNonNull(facade, "UniversityFacade must not be null.");
        loadData();
    }

    @FXML
    private void onRefresh() {
        refreshSchedule();
        refreshCourseSlots();
    }

    @FXML
    private void onAddSlot() {
        if (facade == null) {
            return;
        }
        Course course = courseComboBox.getValue();
        if (course == null) {
            warn("No Course Selected", "Please select a course before adding a time slot.");
            return;
        }
        DayOfWeek day = dayComboBox.getValue();
        if (day == null) {
            warn("No Day Selected", "Please select a day for the time slot.");
            return;
        }
        LocalTime start = parseTime(startTimeField.getText(), "Start time");
        if (start == null) {
            return;
        }
        LocalTime end = parseTime(endTimeField.getText(), "End time");
        if (end == null) {
            return;
        }
        if (!start.isBefore(end)) {
            warn("Invalid Time Range", "Start time must be before end time.");
            return;
        }

        try {
            facade.addTimeSlot(course.getCode(), day, start, end);
            startTimeField.clear();
            endTimeField.clear();
            refreshCourseSlots();
            refreshSchedule();
            info("Time Slot Added", course.getCode() + " scheduled on "
                    + formatDay(day) + " " + start.format(TIME_FORMAT) + " - " + end.format(TIME_FORMAT) + ".");
        } catch (RuntimeException ex) {
            error("Unable to Add Time Slot", extractMessage(ex));
        }
    }

    @FXML
    private void onDeleteSlot() {
        if (facade == null) {
            return;
        }
        TimeSlot slot = slotsTable.getSelectionModel().getSelectedItem();
        if (slot == null) {
            warn("No Slot Selected", "Please select a time slot to delete.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Time Slot Deletion");
        confirm.setHeaderText("Delete " + slot.getCourseCode() + " slot on " + formatDay(slot.getDay()) + "?");
        confirm.setContentText("This removes the slot "
                + slot.getStartTime().format(TIME_FORMAT) + " - " + slot.getEndTime().format(TIME_FORMAT)
                + " from the weekly timetable. Do you want to continue?");
        Optional<ButtonType> choice = confirm.showAndWait();
        if (choice.isEmpty() || choice.get() != ButtonType.OK) {
            return;
        }

        try {
            facade.deleteTimeSlot(slot.getId());
            refreshCourseSlots();
            refreshSchedule();
        } catch (RuntimeException ex) {
            error("Unable to Delete Time Slot", extractMessage(ex));
        }
    }

    private void configureSelectors() {
        studentComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Student s) {
                return s == null ? "" : s.getId() + " \u2014 " + s.getName();
            }

            @Override
            public Student fromString(String value) {
                return null;
            }
        });
        studentComboBox.valueProperty().addListener((obs, o, n) -> refreshSchedule());

        courseComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Course c) {
                return c == null ? "" : c.getCode() + " \u2014 " + c.getTitle();
            }

            @Override
            public Course fromString(String value) {
                return null;
            }
        });
        courseComboBox.valueProperty().addListener((obs, o, n) -> {
            refreshCourseSlots();
            updateButtonStates();
        });

        dayComboBox.setItems(FXCollections.observableArrayList(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY));
        dayComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(DayOfWeek d) {
                return d == null ? "" : formatDay(d);
            }

            @Override
            public DayOfWeek fromString(String value) {
                return null;
            }
        });
    }

    private void configureScheduleTable() {
        timetableTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        Label placeholder = new Label("No scheduled classes for this student yet.");
        placeholder.getStyleClass().add("empty-state-label");
        timetableTable.setPlaceholder(placeholder);

        dayColumn.setCellValueFactory(c -> new SimpleStringProperty(formatDay(c.getValue().slot().getDay())));
        timeColumn.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().slot().getStartTime().format(TIME_FORMAT) + " - "
                        + c.getValue().slot().getEndTime().format(TIME_FORMAT)));
        codeColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().course().getCode()));
        titleColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().course().getTitle()));
        typeColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().course().getType()));
        typeColumn.setCellFactory(col -> new CourseTypeBadgeCell());
        timetableTable.setItems(scheduleRows);
    }

    private void configureSlotsTable() {
        slotsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        Label placeholder = new Label("No time slots for this course.");
        placeholder.getStyleClass().add("empty-state-label");
        slotsTable.setPlaceholder(placeholder);

        slotDayColumn.setCellValueFactory(c -> new SimpleStringProperty(formatDay(c.getValue().getDay())));
        slotStartColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStartTime().format(TIME_FORMAT)));
        slotEndColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEndTime().format(TIME_FORMAT)));
        slotsTable.setItems(courseSlots);
        slotsTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> updateButtonStates());
    }

    private void loadData() {
        if (facade == null) {
            return;
        }
        try {
            List<Student> students = facade.getAllStudents();
            studentComboBox.setItems(FXCollections.observableArrayList(students));
            List<Course> courses = facade.getAllCourses();
            courseComboBox.setItems(FXCollections.observableArrayList(courses));
            if (!students.isEmpty()) {
                studentComboBox.getSelectionModel().selectFirst();
            }
            if (!courses.isEmpty()) {
                courseComboBox.getSelectionModel().selectFirst();
            }
            refreshSchedule();
            refreshCourseSlots();
            updateButtonStates();
        } catch (RuntimeException ex) {
            error("Load Error", extractMessage(ex));
        }
    }

    private void refreshSchedule() {
        Student student = studentComboBox.getValue();
        if (facade == null || student == null) {
            scheduleRows.clear();
            summaryLabel.setText("0 courses | 0 slots");
            return;
        }
        try {
            List<Course> enrolled = facade.getEnrolledCourses(student.getId());
            Map<String, Course> byCode = new HashMap<>();
            for (Course c : enrolled) {
                byCode.put(c.getCode(), c);
            }
            List<ScheduleRow> rows = new ArrayList<>();
            for (TimeSlot slot : facade.getStudentTimetable(student.getId())) {
                Course course = byCode.get(slot.getCourseCode());
                if (course != null) {
                    rows.add(new ScheduleRow(slot, course));
                }
            }
            rows.sort(Comparator
                    .comparingInt((ScheduleRow r) -> r.slot().getDay().getValue())
                    .thenComparing(r -> r.slot().getStartTime()));
            scheduleRows.setAll(rows);
            summaryLabel.setText(enrolled.size() + " courses | " + rows.size() + " slots");
        } catch (RuntimeException ex) {
            error("Load Error", extractMessage(ex));
        }
    }

    private void refreshCourseSlots() {
        Course course = courseComboBox.getValue();
        if (facade == null || course == null) {
            courseSlots.clear();
            return;
        }
        try {
            List<TimeSlot> slots = new ArrayList<>(facade.getTimeSlotsByCourse(course.getCode()));
            slots.sort(Comparator
                    .comparingInt((TimeSlot s) -> s.getDay().getValue())
                    .thenComparing(TimeSlot::getStartTime));
            courseSlots.setAll(slots);
        } catch (RuntimeException ex) {
            error("Load Error", extractMessage(ex));
        }
    }

    private void updateButtonStates() {
        addSlotButton.setDisable(courseComboBox.getValue() == null);
        deleteSlotButton.setDisable(slotsTable.getSelectionModel().getSelectedItem() == null);
    }

    private LocalTime parseTime(String raw, String label) {
        String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) {
            warn("Missing Time", label + " is required (format HH:mm, e.g. 09:00).");
            return null;
        }
        try {
            return LocalTime.parse(text, TIME_FORMAT);
        } catch (DateTimeParseException ex) {
            warn("Invalid Time Format", label + " must use 24-hour HH:mm format (e.g. 09:00 or 14:30).");
            return null;
        }
    }

    private static String formatDay(DayOfWeek day) {
        return day.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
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

    private static void warn(String header, String content) {
        show(Alert.AlertType.WARNING, "Validation Error", header, content);
    }

    private static void info(String header, String content) {
        show(Alert.AlertType.INFORMATION, "Timetable Updated", header, content);
    }

    private static void error(String header, String content) {
        show(Alert.AlertType.ERROR, "Timetable Error", header, content);
    }

    private static void show(Alert.AlertType type, String title, String header, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    /** Display row pairing a student's scheduled {@link TimeSlot} with its {@link Course}. */
    private record ScheduleRow(TimeSlot slot, Course course) {
    }

    /** Renders each {@link CourseType} as a colored pill badge matching the Dashboard donut colors. */
    private static final class CourseTypeBadgeCell extends TableCell<ScheduleRow, CourseType> {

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
