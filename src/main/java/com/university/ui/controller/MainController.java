package com.university.ui.controller;

import com.university.facade.UniversityFacade;
import com.university.observer.CourseDroppedEvent;
import com.university.observer.GradeChangedEvent;
import com.university.observer.GradeListener;
import com.university.observer.RegistrationEvent;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Shell controller managing the EELU navy sidebar, top search bar, live notification bell badge,
 * and center content container in {@code main.fxml}.
 * Contains zero business logic and communicates exclusively through {@link UniversityFacade}.
 * Design pattern: Observer pattern (implements {@link GradeListener} for the header unread badge;
 * Facade-only access).
 */
public class MainController implements GradeListener {

    private static final String ACTIVE_NAV_CLASS = "nav-button-active";
    private static final String ROUTE_DASHBOARD = "dashboard";
    private static final String ROUTE_STUDENTS = "students";
    private static final String ROUTE_COURSES = "courses";
    private static final String ROUTE_REGISTRATION = "registration";
    private static final String ROUTE_GRADES = "grades";
    private static final String ROUTE_TIMETABLE = "timetable";

    @FXML
    private StackPane contentPane;

    @FXML
    private Button dashboardButton;

    @FXML
    private Button studentsButton;

    @FXML
    private Button coursesButton;

    @FXML
    private Button registrationButton;

    @FXML
    private Button gradesButton;

    @FXML
    private Button timetableButton;

    @FXML
    private TextField searchField;

    @FXML
    private Label searchHintLabel;

    @FXML
    private Label unreadBadgeLabel;

    private UniversityFacade facade;
    private ScreenController activeController;
    private List<Button> navButtons;
    private String activeRoute = ROUTE_DASHBOARD;
    private int unreadCount;
    private volatile boolean active;

    @FXML
    private void initialize() {
        navButtons = List.of(
                dashboardButton,
                studentsButton,
                coursesButton,
                registrationButton,
                gradesButton,
                timetableButton
        );
        searchField.textProperty().addListener((obs, oldVal, newVal) -> hideSearchHint());
        updateUnreadBadge();
    }

    /**
     * Injects the shared {@link UniversityFacade}, subscribes the header bell badge to live
     * academic notifications, and loads the Dashboard screen by default.
     *
     * @param facade shared application facade
     */
    public void setFacade(UniversityFacade facade) {
        Objects.requireNonNull(facade, "UniversityFacade must not be null.");
        if (this.facade != null) {
            this.facade.removeGradeListener(this);
        }
        this.facade = facade;
        this.active = true;
        this.unreadCount = 0;
        updateUnreadBadge();
        this.facade.addGradeListener(this);
        navigateToRoute(ROUTE_DASHBOARD);
    }

    /**
     * Cleanly unregisters the header listener and unloads the currently active screen controller.
     */
    public void shutdown() {
        active = false;
        if (facade != null) {
            facade.removeGradeListener(this);
        }
        unloadActiveController();
    }

    @FXML
    private void onShowDashboard() {
        navigateToRoute(ROUTE_DASHBOARD);
    }

    @FXML
    private void onShowStudents() {
        navigateToRoute(ROUTE_STUDENTS);
    }

    @FXML
    private void onShowCourses() {
        navigateToRoute(ROUTE_COURSES);
    }

    @FXML
    private void onShowRegistration() {
        navigateToRoute(ROUTE_REGISTRATION);
    }

    @FXML
    private void onShowGrades() {
        navigateToRoute(ROUTE_GRADES);
    }

    @FXML
    private void onShowTimetable() {
        navigateToRoute(ROUTE_TIMETABLE);
    }

    @FXML
    private void onQuickSearch() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            hideSearchHint();
            return;
        }
        String matchedRoute = matchRouteQuery(query);
        if (matchedRoute != null) {
            searchField.clear();
            hideSearchHint();
            navigateToRoute(matchedRoute);
        } else {
            showSearchHint("Try: dashboard, students, courses, registration, grades, timetable");
        }
    }

    @FXML
    private void onNotificationBellClicked() {
        unreadCount = 0;
        updateUnreadBadge();
        navigateToRoute(ROUTE_DASHBOARD);
    }

    @FXML
    private void onExit() {
        shutdown();
        Platform.exit();
    }

    @Override
    public void onGradeChanged(GradeChangedEvent event) {
        incrementUnreadIfAwayFromDashboard();
    }

    @Override
    public void onCourseRegistered(RegistrationEvent event) {
        incrementUnreadIfAwayFromDashboard();
    }

    @Override
    public void onCourseDropped(CourseDroppedEvent event) {
        incrementUnreadIfAwayFromDashboard();
    }

    private void incrementUnreadIfAwayFromDashboard() {
        Platform.runLater(() -> {
            if (!active) {
                return;
            }
            if (!ROUTE_DASHBOARD.equals(activeRoute)) {
                unreadCount++;
                updateUnreadBadge();
            }
        });
    }

    private void navigateToRoute(String routeKey) {
        if (routeKey == null || routeKey.isBlank()) {
            return;
        }
        String normalized = routeKey.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case ROUTE_DASHBOARD -> loadScreen("/fxml/dashboard.fxml", dashboardButton, ROUTE_DASHBOARD);
            case ROUTE_STUDENTS -> loadScreen("/fxml/students.fxml", studentsButton, ROUTE_STUDENTS);
            case ROUTE_COURSES -> loadScreen("/fxml/courses.fxml", coursesButton, ROUTE_COURSES);
            case ROUTE_REGISTRATION -> loadScreen("/fxml/registration.fxml", registrationButton, ROUTE_REGISTRATION);
            case ROUTE_GRADES -> loadScreen("/fxml/grades.fxml", gradesButton, ROUTE_GRADES);
            case ROUTE_TIMETABLE -> loadScreen("/fxml/timetable.fxml", timetableButton, ROUTE_TIMETABLE);
            default -> showSearchHint("Unknown view: " + routeKey);
        }
    }

    private void loadScreen(String fxmlPath, Button selectedButton, String routeKey) {
        try {
            URL resource = getClass().getResource(fxmlPath);
            if (resource == null) {
                throw new IOException("FXML resource not found: " + fxmlPath);
            }

            FXMLLoader loader = new FXMLLoader(resource);
            Node view = loader.load();
            Object controller = loader.getController();

            unloadActiveController();

            if (controller instanceof ScreenController screenController) {
                activeController = screenController;
                screenController.setNavigator(this::navigateToRoute);
                if (facade != null) {
                    screenController.setFacade(facade);
                }
            } else {
                activeController = null;
            }

            activeRoute = routeKey;
            if (ROUTE_DASHBOARD.equals(routeKey)) {
                unreadCount = 0;
                updateUnreadBadge();
            }

            contentPane.getChildren().setAll(view);
            updateActiveNavButton(selectedButton);
        } catch (IOException | RuntimeException ex) {
            showNavigationError(fxmlPath, ex);
        }
    }

    private void unloadActiveController() {
        if (activeController != null) {
            try {
                activeController.onUnload();
            } finally {
                activeController = null;
            }
        }
    }

    private void updateActiveNavButton(Button selectedButton) {
        if (navButtons == null) {
            return;
        }
        for (Button button : navButtons) {
            button.getStyleClass().remove(ACTIVE_NAV_CLASS);
        }
        if (selectedButton != null && !selectedButton.getStyleClass().contains(ACTIVE_NAV_CLASS)) {
            selectedButton.getStyleClass().add(ACTIVE_NAV_CLASS);
        }
    }

    private void updateUnreadBadge() {
        if (unreadBadgeLabel == null) {
            return;
        }
        boolean hasUnread = unreadCount > 0;
        unreadBadgeLabel.setVisible(hasUnread);
        unreadBadgeLabel.setManaged(hasUnread);
        if (hasUnread) {
            unreadBadgeLabel.setText(unreadCount > 99 ? "99+" : String.valueOf(unreadCount));
        }
    }

    private String matchRouteQuery(String query) {
        if ("dashboard".startsWith(query) || "home".startsWith(query)) {
            return ROUTE_DASHBOARD;
        }
        if ("students".startsWith(query)) {
            return ROUTE_STUDENTS;
        }
        if ("courses".startsWith(query)) {
            return ROUTE_COURSES;
        }
        if ("registration".startsWith(query) || "enrollments".startsWith(query)) {
            return ROUTE_REGISTRATION;
        }
        if ("grades".startsWith(query) || "gpa".startsWith(query)) {
            return ROUTE_GRADES;
        }
        if ("timetable".startsWith(query) || "schedule".startsWith(query)) {
            return ROUTE_TIMETABLE;
        }
        return null;
    }

    private void showSearchHint(String text) {
        searchHintLabel.setText(text);
        searchHintLabel.setVisible(true);
        searchHintLabel.setManaged(true);
    }

    private void hideSearchHint() {
        searchHintLabel.setVisible(false);
        searchHintLabel.setManaged(false);
    }

    private void showNavigationError(String fxmlPath, Exception ex) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Navigation Error");
        alert.setHeaderText("Unable to load screen: " + fxmlPath);
        String detail = ex.getMessage() != null && !ex.getMessage().isBlank()
                ? ex.getMessage()
                : ex.getClass().getSimpleName();
        alert.setContentText(detail);
        alert.showAndWait();
    }
}
