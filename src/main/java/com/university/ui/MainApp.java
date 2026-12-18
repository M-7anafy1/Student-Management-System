package com.university.ui;

import com.university.facade.UniversityFacade;
import com.university.ui.controller.MainController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.net.URL;

/**
 * JavaFX application entry point for the EELU University Student Management System.
 * Initializes the shared {@link UniversityFacade}, loads the main shell layout and stylesheet,
 * and ensures graceful listener cleanup when the application stops.
 * Design pattern: None (UI entry point; communicates solely through {@link UniversityFacade}).
 */
public class MainApp extends Application {

    private static final String APP_TITLE = "EELU University — Student Management System";
    private static final double INITIAL_WIDTH = 1180.0;
    private static final double INITIAL_HEIGHT = 680.0;
    private static final double MIN_WIDTH = 960.0;
    private static final double MIN_HEIGHT = 620.0;

    private MainController mainController;

    @Override
    public void start(Stage stage) {
        try {
            UniversityFacade facade = new UniversityFacade();
            facade.initializeDemoSystem();

            URL fxmlUrl = getClass().getResource("/fxml/main.fxml");
            if (fxmlUrl == null) {
                throw new IllegalStateException("Missing required FXML resource: /fxml/main.fxml");
            }

            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent root = loader.load();

            mainController = loader.getController();
            mainController.setFacade(facade);

            Rectangle2D visualBounds = Screen.getPrimary().getVisualBounds();
            double safeWidth = Math.min(INITIAL_WIDTH, Math.max(MIN_WIDTH, visualBounds.getWidth() - 40.0));
            double safeHeight = Math.min(INITIAL_HEIGHT, Math.max(MIN_HEIGHT, visualBounds.getHeight() - 40.0));

            Scene scene = new Scene(root, safeWidth, safeHeight);
            URL cssUrl = getClass().getResource("/css/style.css");
            if (cssUrl != null) {
                scene.getStylesheets().add(cssUrl.toExternalForm());
            }

            stage.setTitle(APP_TITLE);
            stage.setMinWidth(Math.min(MIN_WIDTH, visualBounds.getWidth()));
            stage.setMinHeight(Math.min(MIN_HEIGHT, visualBounds.getHeight()));
            stage.setScene(scene);
            stage.setX(visualBounds.getMinX() + (visualBounds.getWidth() - safeWidth) / 2.0);
            stage.setY(visualBounds.getMinY() + (visualBounds.getHeight() - safeHeight) / 2.0);
            stage.setMaximized(true);
            stage.show();
        } catch (Exception ex) {
            showStartupError(ex);
        }
    }

    @Override
    public void stop() {
        if (mainController != null) {
            mainController.shutdown();
        }
    }

    private void showStartupError(Exception ex) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Application Startup Error");
        alert.setHeaderText("Failed to launch EELU Student Management System");
        String detail = ex.getMessage() != null && !ex.getMessage().isBlank()
                ? ex.getMessage()
                : ex.getClass().getSimpleName();
        alert.setContentText(detail);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
