package com.sucms.ui;

import com.sucms.model.Notification;
import com.sucms.model.Role;
import com.sucms.model.User;
import com.sucms.service.CampusSystem;
import com.sucms.service.NotificationService;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Role-specific dashboard: a TabPane whose tabs (modules) depend on the role
 * of the logged-in user, plus a menu bar and a live status bar.
 */
public class DashboardView {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final CampusSystem system;
    private final User user;
    private final Runnable onLogout;

    private final List<ModuleView> modules = new ArrayList<>();
    private final TabPane tabPane = new TabPane();
    private final Label statusLeft = new Label();
    private final Label statusRight = new Label();
    private NotificationsModule notificationsModule;
    private Consumer<Notification> notificationListener;
    private Timeline clock;
    private int unread;

    public DashboardView(CampusSystem system, User user, Runnable onLogout) {
        this.system = system;
        this.user = user;
        this.onLogout = onLogout;
    }

    public Parent getView() {
        createModulesForRole();
        for (ModuleView m : modules) {
            tabPane.getTabs().add(m.getTab());
        }
        // event handler: refresh a module whenever its tab is selected
        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            ModuleView m = moduleFor(newTab);
            if (m != null) {
                m.refresh();
            }
            if (notificationsModule != null && newTab == notificationsModule.getTab()) {
                unread = 0;
                updateNotificationTabTitle();
            }
        });

        BorderPane root = new BorderPane();
        root.setTop(new VBox(createMenuBar(), createHeader()));
        root.setCenter(tabPane);
        root.setBottom(createStatusBar());

        // Notifications can be created by ANY thread (e.g. the background checker).
        // JavaFX controls may only be touched on the JavaFX Application Thread,
        // so the listener hands the work over with Platform.runLater().
        notificationListener = n -> Platform.runLater(() -> onNotification(n));
        system.getNotificationService().addListener(notificationListener);

        // status-bar clock (Timeline runs on the FX thread)
        clock = new Timeline(new KeyFrame(Duration.seconds(1), e -> updateStatusRight()));
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();

        refreshAll();
        statusLeft.setText("Logged in as " + user.getName() + " (" + user.getRole() + ")");
        return root;
    }

    /** Different users get different modules. */
    private void createModulesForRole() {
        Role role = user.getRole();
        modules.add(new ProfileModule(system, user));
        if (role == Role.ADMINISTRATOR) {
            modules.add(new UsersModule(system, user));
        }
        if (role == Role.STUDENT || role == Role.FACULTY || role == Role.ADMINISTRATOR) {
            modules.add(new AcademicsModule(system, user));
        }
        if (role != Role.EVENT_COORDINATOR) {
            modules.add(new LibraryModule(system, user));
        }
        if (role != Role.LIBRARIAN) {
            modules.add(new EventsModule(system, user));
        }
        notificationsModule = new NotificationsModule(system, user);
        modules.add(notificationsModule);
        modules.add(new ReportsModule(system, user));
    }

    private MenuBar createMenuBar() {
        MenuItem refresh = new MenuItem("Refresh all");
        refresh.setAccelerator(KeyCombination.keyCombination("Shortcut+R"));
        refresh.setOnAction(e -> refreshAll());
        MenuItem logout = new MenuItem("Logout");
        logout.setOnAction(e -> logout());
        MenuItem exit = new MenuItem("Exit");
        exit.setOnAction(e -> Platform.exit());
        Menu file = new Menu("File", null, refresh, logout, exit);

        Menu go = new Menu("Go to");
        for (ModuleView m : modules) {
            MenuItem item = new MenuItem(m.getTitle());
            item.setOnAction(e -> tabPane.getSelectionModel().select(m.getTab()));
            go.getItems().add(item);
        }

        MenuItem about = new MenuItem("About SUCMS");
        about.setOnAction(e -> UiUtil.info("Smart University Campus Management System",
                "Java OOP + JavaFX project.\nDemonstrates classes, encapsulation, inheritance, polymorphism, "
                        + "abstract classes, interfaces, exception handling, event handling and multithreading."));
        Menu help = new Menu("Help", null, about);
        return new MenuBar(file, go, help);
    }

    private HBox createHeader() {
        Label appName = new Label("SUCMS");
        appName.getStyleClass().add("header-title");
        // getDashboardMessage() is abstract in User and overridden in every subclass
        Label welcome = new Label(user.getDashboardMessage());
        welcome.getStyleClass().add("header-sub");
        welcome.setWrapText(true);
        VBox text = new VBox(2, appName, welcome);

        Label badge = new Label(user.getRole().getDisplayName());
        badge.getStyleClass().add("role-badge");
        Button logoutBtn = UiUtil.button("Logout", e -> logout());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(14, text, spacer, badge, logoutBtn);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(12, 18, 12, 18));
        header.getStyleClass().add("header");
        return header;
    }

    private HBox createStatusBar() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox bar = new HBox(10, statusLeft, spacer, statusRight);
        bar.getStyleClass().add("status-bar");
        bar.setPadding(new Insets(5, 12, 5, 12));
        return bar;
    }

    /** Runs on the FX thread (via Platform.runLater). */
    private void onNotification(Notification n) {
        NotificationService ns = system.getNotificationService();
        if (!ns.isVisibleTo(n, user)) {
            return;
        }
        notificationsModule.refresh();
        if (tabPane.getSelectionModel().getSelectedItem() != notificationsModule.getTab()) {
            unread++;
            updateNotificationTabTitle();
        }
        statusLeft.setText("New notification: " + n.getMessage());
    }

    private void updateNotificationTabTitle() {
        notificationsModule.getTab().setText(unread > 0
                ? notificationsModule.getTitle() + " (" + unread + ")"
                : notificationsModule.getTitle());
    }

    private void updateStatusRight() {
        NotificationService ns = system.getNotificationService();
        String last = ns.getLastCheck() == null ? "pending" : ns.getLastCheck().format(TIME);
        statusRight.setText("Background checker: " + (ns.isRunning() ? "RUNNING" : "STOPPED")
                + "  |  last check " + last + "  |  " + LocalTime.now().format(TIME));
    }

    private void refreshAll() {
        for (ModuleView m : modules) {
            m.refresh();
        }
        updateStatusRight();
    }

    /** Selects a tab by title (used by the screenshot tool). */
    void selectTab(String title) {
        for (ModuleView m : modules) {
            if (m.getTitle().equals(title)) {
                tabPane.getSelectionModel().select(m.getTab());
            }
        }
    }

    ModuleView currentModule() {
        return moduleFor(tabPane.getSelectionModel().getSelectedItem());
    }

    private ModuleView moduleFor(Tab tab) {
        for (ModuleView m : modules) {
            if (m.getTab() == tab) {
                return m;
            }
        }
        return null;
    }

    private void logout() {
        if (UiUtil.confirm("Logout", "Do you want to log out?")) {
            onLogout.run();
        }
    }

    /** Called when leaving the dashboard so no listeners/timers leak. */
    public void dispose() {
        if (notificationListener != null) {
            system.getNotificationService().removeListener(notificationListener);
        }
        if (clock != null) {
            clock.stop();
        }
    }
}
