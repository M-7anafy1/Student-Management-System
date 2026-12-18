package com.university.ui.controller;

import com.university.facade.UniversityFacade;

import java.util.function.Consumer;

/**
 * Lifecycle contract implemented by content screen controllers hosted inside {@link MainController}.
 * Allows {@link MainController} to inject the shared {@link UniversityFacade}, provide a route
 * navigation callback, and cleanly release resources (such as Observer listeners) before unloading.
 * Design pattern: None (UI layer contract enforcing Facade-only access and zero business logic).
 */
public interface ScreenController {

    /**
     * Injects the shared {@link UniversityFacade} and initializes the screen's UI state.
     *
     * @param facade shared application facade
     */
    void setFacade(UniversityFacade facade);

    /**
     * Injects a route navigation callback (e.g., {@code "students"}, {@code "courses"},
     * {@code "registration"}, {@code "grades"}, {@code "timetable"}) so screen controls can
     * trigger navigation without coupling directly to {@link MainController}.
     *
     * @param navigator consumer accepting a target route key
     */
    default void setNavigator(Consumer<String> navigator) {
        // Optional callback; ignored by screens that do not initiate navigation.
    }

    /**
     * Invoked by {@link MainController} before navigating away from this screen or exiting the app.
     * Override to unregister listeners or release view resources cleanly.
     */
    default void onUnload() {
        // No cleanup required by default.
    }
}
