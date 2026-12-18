package com.university.ui.controller;

import com.university.facade.UniversityFacade;
import com.university.facade.UniversityFacade.UpcomingSlot;
import com.university.model.CourseType;
import com.university.model.TimeSlot;
import com.university.observer.CourseDroppedEvent;
import com.university.observer.GradeChangedEvent;
import com.university.observer.GradeListener;
import com.university.observer.RegistrationEvent;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.image.Image;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

import java.net.URL;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Controller for the upgraded EELU University Dashboard screen ({@code dashboard.fxml}).
 * Renders the campus hero banner, KPI cards, Enrollment donut chart, GPA distribution bar chart,
 * upcoming timetable preview, Quick Actions tiles, and a live newest-first notifications feed.
 * Contains zero business logic and communicates exclusively through {@link UniversityFacade}.
 * Design pattern: Observer pattern (implements {@link GradeListener} via {@link UniversityFacade}).
 */
public class DashboardController implements ScreenController, GradeListener {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter SLOT_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String EMPTY_LOG_MESSAGE =
            "No activity yet. Registrations, drops, and grade updates will appear here live.";
    private static final List<String> BANNER_IMAGE_CANDIDATES = List.of(
            "/images/campus.jpeg",
            "/images/campus.jpg",
            "/images/campus.png"
    );
    private static final int UPCOMING_SLOTS_LIMIT = 4;

    @FXML
    private StackPane heroBanner;

    @FXML
    private Region heroImageLayer;

    @FXML
    private Label heroSubtitleLabel;

    @FXML
    private Label totalStudentsLabel;

    @FXML
    private Label totalCoursesLabel;

    @FXML
    private Label totalEnrollmentsLabel;

    @FXML
    private Label avgGpaLabel;

    @FXML
    private PieChart enrollmentPieChart;

    @FXML
    private Label donutTotalLabel;

    @FXML
    private Label donutSubLabel;

    @FXML
    private Label coreLegendLabel;

    @FXML
    private Label electiveLegendLabel;

    @FXML
    private Label labLegendLabel;

    @FXML
    private BarChart<String, Number> gpaBarChart;

    @FXML
    private CategoryAxis gpaXAxis;

    @FXML
    private NumberAxis gpaYAxis;

    @FXML
    private VBox upcomingTimetableBox;

    @FXML
    private ListView<String> notificationsListView;

    private UniversityFacade facade;
    private Consumer<String> navigator;
    private volatile boolean active;

    @FXML
    private void initialize() {
        configureHeroBanner();
        configureActivityList();
    }

    @Override
    public void setFacade(UniversityFacade facade) {
        Objects.requireNonNull(facade, "UniversityFacade must not be null.");
        onUnload();
        this.facade = facade;
        this.active = true;
        refreshAll();
        this.facade.addGradeListener(this);
    }

    @Override
    public void setNavigator(Consumer<String> navigator) {
        this.navigator = navigator;
    }

    @Override
    public void onUnload() {
        active = false;
        if (facade != null) {
            facade.removeGradeListener(this);
        }
    }

    @FXML
    private void onRefresh() {
        refreshAll();
    }

    @FXML
    private void onViewAllTimetable() {
        navigate("timetable");
    }

    @FXML
    private void onViewAllActivity() {
        navigate("registration");
    }

    @FXML
    private void onQuickAddStudent() {
        navigate("students");
    }

    @FXML
    private void onQuickAddCourse() {
        navigate("courses");
    }

    @FXML
    private void onQuickRegisterStudent() {
        navigate("registration");
    }

    @FXML
    private void onQuickManageGrades() {
        navigate("grades");
    }

    @Override
    public void onGradeChanged(GradeChangedEvent event) {
        handleLiveEvent(event.timestamp(), event.message());
    }

    @Override
    public void onCourseRegistered(RegistrationEvent event) {
        handleLiveEvent(event.timestamp(), event.message());
    }

    @Override
    public void onCourseDropped(CourseDroppedEvent event) {
        handleLiveEvent(event.timestamp(), event.message());
    }

    private void handleLiveEvent(LocalDateTime timestamp, String message) {
        String formatted = "[" + timestamp.format(TIME_FORMAT) + "] " + message;
        Platform.runLater(() -> {
            if (!active || facade == null) {
                return;
            }
            notificationsListView.getItems().add(0, formatted);
            refreshMetricsAndCharts();
        });
    }

    private void configureHeroBanner() {
        Rectangle clip = new Rectangle();
        clip.setArcWidth(28.0);
        clip.setArcHeight(28.0);
        clip.widthProperty().bind(heroBanner.widthProperty());
        clip.heightProperty().bind(heroBanner.heightProperty());
        heroBanner.setClip(clip);

        for (String path : BANNER_IMAGE_CANDIDATES) {
            URL url = getClass().getResource(path);
            if (url != null) {
                try {
                    Image image = new Image(url.toExternalForm(), false);
                    if (!image.isError() && image.getWidth() > 0 && image.getHeight() > 0) {
                        // Size campus image on the right side without affecting layout width.
                        BackgroundSize bannerImgSize = new BackgroundSize(
                                0.48, BackgroundSize.AUTO, true, false, false, false);
                        BackgroundImage bgImage = new BackgroundImage(
                                image,
                                BackgroundRepeat.NO_REPEAT,
                                BackgroundRepeat.NO_REPEAT,
                                new BackgroundPosition(Side.RIGHT, 0.0, true, Side.TOP, 0.55, true),
                                bannerImgSize
                        );
                        heroImageLayer.setBackground(new Background(bgImage));
                        return;
                    }
                } catch (RuntimeException ignored) {
                    // Fall back cleanly to CSS banner gradient if image cannot be decoded.
                }
            }
        }
        heroImageLayer.setVisible(false);
        heroImageLayer.setManaged(false);
    }

    private void configureActivityList() {
        Label placeholder = new Label(EMPTY_LOG_MESSAGE);
        placeholder.getStyleClass().add("empty-state-label");
        placeholder.setWrapText(true);
        notificationsListView.setPlaceholder(placeholder);
        notificationsListView.setCellFactory(listView -> new ActivityListCell());
    }

    private void refreshAll() {
        if (facade == null) {
            return;
        }
        try {
            refreshMetricsAndCharts();
            refreshUpcomingTimetable();
            refreshNotifications();
        } catch (RuntimeException ex) {
            showRefreshError(ex);
        }
    }

    private void refreshMetricsAndCharts() {
        if (facade == null) {
            return;
        }
        String strategyName = facade.getGradingStrategy().getStrategyName();
        heroSubtitleLabel.setText("Student Management System — Active Strategy: " + strategyName);

        totalStudentsLabel.setText(String.valueOf(facade.getStudentCount()));
        totalCoursesLabel.setText(String.valueOf(facade.getCourseCount()));
        int totalEnrollments = facade.getTotalEnrollmentsCount();
        totalEnrollmentsLabel.setText(String.valueOf(totalEnrollments));

        Map<String, Integer> gpaDistribution = facade.getGpaDistribution();
        int gradedCount = gpaDistribution.values().stream().mapToInt(Integer::intValue).sum();
        avgGpaLabel.setText(gradedCount == 0
                ? "N/A"
                : String.format(Locale.US, "%.2f", facade.getAverageGpa()));

        refreshEnrollmentDonut(totalEnrollments);
        refreshGpaBarChart(gpaDistribution);
    }

    private void refreshEnrollmentDonut(int totalEnrollments) {
        Map<CourseType, Integer> byType = facade.getEnrollmentCountsByCourseType();
        int coreCount = byType.getOrDefault(CourseType.CORE, 0);
        int electiveCount = byType.getOrDefault(CourseType.ELECTIVE, 0);
        int labCount = byType.getOrDefault(CourseType.LAB, 0);

        coreLegendLabel.setText(formatLegendCount(coreCount, totalEnrollments));
        electiveLegendLabel.setText(formatLegendCount(electiveCount, totalEnrollments));
        labLegendLabel.setText(formatLegendCount(labCount, totalEnrollments));

        enrollmentPieChart.getData().clear();
        donutTotalLabel.setText(String.valueOf(totalEnrollments));

        if (totalEnrollments == 0) {
            donutSubLabel.setText("No enrollments\nyet");
            PieChart.Data emptySlice = new PieChart.Data("Empty", 1);
            enrollmentPieChart.getData().add(emptySlice);
            applySliceStyle(emptySlice, "slice-empty");
            return;
        }

        donutSubLabel.setText("Enrollments");
        addDonutSlice("Core", coreCount, "slice-core");
        addDonutSlice("Elective", electiveCount, "slice-elective");
        addDonutSlice("Lab", labCount, "slice-lab");
    }

    private void addDonutSlice(String label, int count, String styleClass) {
        if (count <= 0) {
            return;
        }
        PieChart.Data slice = new PieChart.Data(label, count);
        enrollmentPieChart.getData().add(slice);
        applySliceStyle(slice, styleClass);
    }

    private void applySliceStyle(PieChart.Data slice, String styleClass) {
        Node node = slice.getNode();
        if (node != null) {
            node.getStyleClass().add(styleClass);
        } else {
            slice.nodeProperty().addListener((obs, oldNode, newNode) -> {
                if (newNode != null) {
                    newNode.getStyleClass().add(styleClass);
                }
            });
        }
    }

    private void refreshGpaBarChart(Map<String, Integer> distribution) {
        gpaBarChart.getData().clear();
        gpaXAxis.getCategories().setAll(distribution.keySet());

        int maxValue = distribution.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        gpaYAxis.setAutoRanging(false);
        gpaYAxis.setLowerBound(0);
        int upperBound = Math.max(4, maxValue + 1);
        gpaYAxis.setUpperBound(upperBound);
        gpaYAxis.setTickUnit(Math.max(1, (int) Math.ceil(upperBound / 4.0)));

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Map.Entry<String, Integer> entry : distribution.entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        gpaBarChart.getData().add(series);
    }

    private void refreshUpcomingTimetable() {
        upcomingTimetableBox.getChildren().clear();
        List<UpcomingSlot> slots = facade.getUpcomingTimeSlots(UPCOMING_SLOTS_LIMIT);
        if (slots.isEmpty()) {
            Label empty = new Label("No scheduled classes yet.");
            empty.getStyleClass().add("empty-state-label");
            upcomingTimetableBox.getChildren().add(empty);
            return;
        }

        for (UpcomingSlot upcoming : slots) {
            upcomingTimetableBox.getChildren().add(buildTimetableRow(upcoming));
        }
    }

    private HBox buildTimetableRow(UpcomingSlot upcoming) {
        TimeSlot slot = upcoming.timeSlot();

        StackPane badge = new StackPane();
        badge.setPrefSize(34.0, 34.0);
        badge.setMinSize(34.0, 34.0);
        badge.getStyleClass().addAll("slot-badge", badgeClassFor(upcoming.courseType()));

        Label badgeLetter = new Label(shortTypeLetter(upcoming.courseType()));
        badgeLetter.getStyleClass().add("slot-badge-text");
        badge.getChildren().add(badgeLetter);

        Label courseLabel = new Label(slot.getCourseCode() + " • " + upcoming.courseTitle());
        courseLabel.getStyleClass().add("slot-title");

        String dayLabel = formatDay(slot.getDay());
        String timeRange = slot.getStartTime().format(SLOT_TIME_FORMAT)
                + " - " + slot.getEndTime().format(SLOT_TIME_FORMAT);
        Label timeLabel = new Label(dayLabel + " • " + timeRange);
        timeLabel.getStyleClass().add("slot-meta");

        VBox details = new VBox(2.0, courseLabel, timeLabel);
        HBox.setHgrow(details, Priority.ALWAYS);

        HBox row = new HBox(10.0, badge, details);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("timetable-preview-row");
        return row;
    }

    /**
     * Loads notification history from the facade in newest-first order.
     */
    private void refreshNotifications() {
        notificationsListView.getItems().clear();
        List<String> history = facade.getNotificationLog();
        for (int i = history.size() - 1; i >= 0; i--) {
            notificationsListView.getItems().add(history.get(i));
        }
    }

    private void navigate(String routeKey) {
        if (navigator != null) {
            navigator.accept(routeKey);
        }
    }

    private static String formatLegendCount(int count, int total) {
        int pct = total == 0 ? 0 : (int) Math.round((count * 100.0) / total);
        return count + " (" + pct + "%)";
    }

    private static String formatDay(DayOfWeek day) {
        return day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
    }

    private static String badgeClassFor(CourseType type) {
        return switch (type) {
            case CORE -> "slot-badge-core";
            case ELECTIVE -> "slot-badge-elective";
            case LAB -> "slot-badge-lab";
        };
    }

    private static String shortTypeLetter(CourseType type) {
        return switch (type) {
            case CORE -> "C";
            case ELECTIVE -> "E";
            case LAB -> "L";
        };
    }

    private void showRefreshError(RuntimeException ex) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Dashboard Error");
        alert.setHeaderText("Could not refresh dashboard data");
        String detail = ex.getMessage() != null && !ex.getMessage().isBlank()
                ? ex.getMessage()
                : ex.getClass().getSimpleName();
        alert.setContentText(detail);
        alert.showAndWait();
    }

    /**
     * Custom {@link ListCell} rendering each notification entry with a colored event pill,
     * summary message, and right-aligned timestamp.
     */
    private static final class ActivityListCell extends ListCell<String> {

        private final Label badgeLabel = new Label();
        private final Label messageLabel = new Label();
        private final Label timeLabel = new Label();
        private final HBox container = new HBox(10.0);

        private ActivityListCell() {
            badgeLabel.getStyleClass().add("activity-pill");
            messageLabel.getStyleClass().add("activity-message");
            messageLabel.setWrapText(true);
            timeLabel.getStyleClass().add("activity-time");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            container.setAlignment(Pos.CENTER_LEFT);
            container.getChildren().addAll(badgeLabel, messageLabel, spacer, timeLabel);
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                return;
            }

            String timestamp = "";
            String body = item;
            if (item.startsWith("[") && item.indexOf(']') > 1) {
                int closeIdx = item.indexOf(']');
                timestamp = item.substring(1, closeIdx);
                body = item.substring(closeIdx + 1).trim();
            }

            badgeLabel.getStyleClass().removeAll(
                    "pill-registered", "pill-dropped", "pill-grade", "pill-info");
            String lower = body.toLowerCase(Locale.ROOT);
            if (lower.contains("registered") || lower.contains("enrolled")) {
                badgeLabel.setText("REGISTERED");
                badgeLabel.getStyleClass().add("pill-registered");
            } else if (lower.contains("dropped")) {
                badgeLabel.setText("DROPPED");
                badgeLabel.getStyleClass().add("pill-dropped");
            } else if (lower.contains("grade")) {
                badgeLabel.setText("GRADE");
                badgeLabel.getStyleClass().add("pill-grade");
            } else {
                badgeLabel.setText("INFO");
                badgeLabel.getStyleClass().add("pill-info");
            }

            messageLabel.setText(body);
            timeLabel.setText(timestamp);
            setText(null);
            setGraphic(container);
        }
    }
}
