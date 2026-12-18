package com.sucms.ui;

import com.sucms.model.User;
import com.sucms.service.CampusSystem;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX entry point. Shows the login screen, then the role-specific dashboard.
 */
public class MainApp extends Application {

    /** How often the background notification checker runs (milliseconds). */
    private static final long CHECK_INTERVAL_MS = 15_000;

    private Stage stage;
    private CampusSystem system;
    private DashboardView dashboard;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        this.system = CampusSystem.getInstance();

        // THREAD 1: background checker for overdue books / upcoming events
        system.getNotificationService().startBackgroundChecker(
                system.getLibraryService(), system.getEventService(), CHECK_INTERVAL_MS);

        stage.setTitle("SUCMS - Smart University Campus Management System");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        showLogin();
        stage.show();
    }

    private void showLogin() {
        if (dashboard != null) {
            dashboard.dispose();
            dashboard = null;
        }
        LoginView login = new LoginView(system, this::showDashboard);
        setScene(login.getView(), 560, 620);
    }

    private void showDashboard(User user) {
        dashboard = new DashboardView(system, user, this::showLogin);
        setScene(dashboard.getView(), 1280, 800);
    }

    private void setScene(Parent root, double width, double height) {
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(getClass().getResource("/com/sucms/styles.css").toExternalForm());
        stage.setScene(scene);
        stage.centerOnScreen();
    }

    @Override
    public void stop() {
        system.getNotificationService().stopBackgroundChecker();
        if (dashboard != null) {
            dashboard.dispose();
        }
        Platform.exit();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
