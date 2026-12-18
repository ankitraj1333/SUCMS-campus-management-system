package com.sucms.ui;

import com.sucms.model.Notification;
import com.sucms.model.NotificationType;
import com.sucms.model.User;
import com.sucms.service.CampusSystem;
import com.sucms.service.NotificationService;
import java.time.LocalDate;
import java.util.List;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Notification centre: shows notifications for the current user, updated live by the background thread. */
public class NotificationsModule extends ModuleView {

    private static final String ALL_TYPES = "All types";

    private final ListView<Notification> listView = new ListView<>();
    private final ComboBox<String> typeFilter = new ComboBox<>();
    private final Label countLabel = new Label();
    private final Label checkResult = new Label();

    public NotificationsModule(CampusSystem system, User user) {
        super(system, user);
    }

    @Override
    public String getTitle() {
        return "Notifications";
    }

    @Override
    protected Node build() {
        typeFilter.getItems().add(ALL_TYPES);
        for (NotificationType t : NotificationType.values()) {
            typeFilter.getItems().add(t.name());
        }
        typeFilter.setValue(ALL_TYPES);
        typeFilter.setOnAction(e -> refresh());

        listView.setPrefHeight(480);
        listView.setPlaceholder(new Label("No notifications yet"));
        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Notification n, boolean empty) {
                super.updateItem(n, empty);
                getStyleClass().removeAll("note-overdue", "note-reminder", "note-event", "note-course");
                if (empty || n == null) {
                    setText(null);
                    return;
                }
                setText(n.toString());
                switch (n.getType()) {
                    case OVERDUE -> getStyleClass().add("note-overdue");
                    case REMINDER -> getStyleClass().add("note-reminder");
                    case EVENT -> getStyleClass().add("note-event");
                    case COURSE, LIBRARY -> getStyleClass().add("note-course");
                    default -> { }
                }
            }
        });

        Button checkNow = UiUtil.primary("Run Overdue / Event Check Now", e -> runCheckInBackground());

        VBox root = UiUtil.card(UiUtil.title("Notification Centre"),
                new HBox(10, new Label("Type:"), typeFilter, countLabel),
                listView,
                new HBox(10, checkNow, checkResult),
                UiUtil.hint("A background thread (\"Notification-Checker\") checks every 15 seconds for overdue books and "
                        + "events in the next " + NotificationService.REMINDER_DAYS + " days. New notifications appear "
                        + "here automatically without freezing the screen."));
        VBox wrapper = new VBox(root);
        wrapper.setPadding(new Insets(16));
        return wrapper;
    }

    /** Runs a check on a separate thread, then updates the GUI with Platform.runLater(). */
    private void runCheckInBackground() {
        checkResult.setText("Checking in background...");
        Thread t = new Thread(() -> {
            int created = system.getNotificationService().runChecks(system.getLibraryService(),
                    system.getEventService(), LocalDate.now());
            Platform.runLater(() -> {
                checkResult.setText(created == 0 ? "Check complete: no new alerts (already notified today)."
                        : "Check complete: " + created + " new notification(s).");
                refresh();
            });
        }, "Manual-Check");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void refresh() {
        List<Notification> list = system.getNotificationService().getNotificationsFor(user);
        String f = typeFilter.getValue();
        if (f != null && !ALL_TYPES.equals(f)) {
            list.removeIf(n -> !n.getType().name().equals(f));
        }
        listView.getItems().setAll(list);
        countLabel.setText(list.size() + " notification(s)");
    }
}
