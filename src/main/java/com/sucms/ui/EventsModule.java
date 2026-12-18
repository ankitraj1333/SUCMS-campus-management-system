package com.sucms.ui;

import com.sucms.exceptions.SucmsException;
import com.sucms.model.Event;
import com.sucms.model.EventCategory;
import com.sucms.model.Registration;
import com.sucms.model.Role;
import com.sucms.model.TicketCategory;
import com.sucms.model.User;
import com.sucms.service.CampusSystem;
import com.sucms.service.EventService;
import com.sucms.util.Validator;
import java.time.LocalDate;
import java.util.List;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Event screen.
 * Coordinator/Admin: create events and monitor registrations/occupancy.
 * Student/Faculty: register (with ticket category), view and cancel registrations.
 */
public class EventsModule extends ModuleView {

    private final TableView<Event> eventTable = UiUtil.table(240, "No events");
    private final TextField searchField = UiUtil.field("Search name, venue or category...");
    private final CheckBox upcomingOnly = new CheckBox("Upcoming only");

    // participant
    private final ComboBox<TicketCategory> ticketBox = new ComboBox<>();
    private final TableView<Registration> myRegs = UiUtil.table(180, "You have no event registrations");

    // coordinator
    private final TableView<Registration> eventRegs = UiUtil.table(180, "Select an event to see its participants");
    private final Label occupancyLabel = new Label("Select an event");
    private final ProgressBar occupancyBar = new ProgressBar(0);
    private final TextField nameField = UiUtil.field("Event name");
    private final ComboBox<EventCategory> categoryBox = new ComboBox<>();
    private final TextField venueField = UiUtil.field("Venue");
    private final DatePicker datePicker = new DatePicker();
    private final TextField timeField = UiUtil.field("HH:mm e.g. 14:30");
    private final TextField capacityField = UiUtil.field("Max participants");
    private final TextField feeField = UiUtil.field("Rs. (0 for free)");

    public EventsModule(CampusSystem system, User user) {
        super(system, user);
    }

    @Override
    public String getTitle() {
        return "Events";
    }

    private EventService events() {
        return system.getEventService();
    }

    private boolean isOrganiser() {
        return is(Role.EVENT_COORDINATOR, Role.ADMINISTRATOR);
    }

    @Override
    protected Node build() {
        eventTable.getColumns().add(UiUtil.col("ID", Event::getEventId, 60));
        eventTable.getColumns().add(UiUtil.col("Event", Event::getName, 190));
        eventTable.getColumns().add(UiUtil.col("Category", Event::getCategory, 120));
        eventTable.getColumns().add(UiUtil.col("Venue", Event::getVenue, 130));
        eventTable.getColumns().add(UiUtil.col("Date", Event::getDate, 95));
        eventTable.getColumns().add(UiUtil.col("Time", Event::getTime, 60));
        eventTable.getColumns().add(UiUtil.col("Registered / Capacity",
                e -> e.getRegisteredCount() + " / " + e.getCapacity(), 140));
        eventTable.getColumns().add(UiUtil.col("Seats Left", Event::getAvailableSeats, 75));
        eventTable.getColumns().add(UiUtil.col("Fee (Rs.)", e -> String.format("%.2f", e.getFee()), 75));

        upcomingOnly.setSelected(true);
        upcomingOnly.setOnAction(e -> refresh());
        searchField.textProperty().addListener((o, a, b) -> refresh());
        HBox.setHgrow(searchField, Priority.ALWAYS);
        eventTable.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> loadEventRegistrations());

        VBox list = UiUtil.card(UiUtil.title("Events"), new HBox(10, searchField, upcomingOnly), eventTable);
        VBox root = new VBox(16);
        root.setPadding(new Insets(16));

        if (isOrganiser()) {
            eventRegs.getColumns().add(UiUtil.col("Reg. ID", Registration::getRegistrationId, 80));
            eventRegs.getColumns().add(UiUtil.col("Participant", r -> r.getParticipantName() + " (" + r.getParticipantId() + ")", 190));
            eventRegs.getColumns().add(UiUtil.col("Role", r -> r.getParticipant().getRole(), 110));
            eventRegs.getColumns().add(UiUtil.col("Ticket", Registration::getTicketCategory, 150));
            eventRegs.getColumns().add(UiUtil.col("Amount (Rs.)", r -> String.format("%.2f", r.calculateAmount()), 95));
            eventRegs.getColumns().add(UiUtil.col("Registered At", Registration::getTimestampText, 140));
            occupancyBar.setPrefWidth(260);
            VBox regs = UiUtil.card(UiUtil.title("Registrations for Selected Event"),
                    new HBox(10, occupancyBar, occupancyLabel), eventRegs);
            HBox.setHgrow(regs, Priority.ALWAYS);

            categoryBox.getItems().addAll(EventCategory.values());
            categoryBox.setPromptText("Choose category");
            datePicker.setPromptText("Pick a date");
            GridPane form = UiUtil.form();
            UiUtil.row(form, 0, "Name", nameField);
            UiUtil.row(form, 1, "Category", categoryBox);
            UiUtil.row(form, 2, "Venue", venueField);
            UiUtil.row(form, 3, "Date", datePicker);
            UiUtil.row(form, 4, "Time", timeField);
            UiUtil.row(form, 5, "Capacity", capacityField);
            UiUtil.row(form, 6, "Base fee", feeField);
            VBox create = UiUtil.card(UiUtil.title("Create Event"), form,
                    UiUtil.hint("Ticket categories offered: General (full fee), Early Bird (20% off), "
                            + "Club Member (50% off), Volunteer (free)."),
                    UiUtil.primary("Create Event", e -> createEvent()));
            create.setMinWidth(340);
            create.setMaxWidth(380);
            root.getChildren().addAll(list, new HBox(16, regs, create));
        } else {
            ticketBox.getItems().addAll(TicketCategory.values());
            ticketBox.setValue(TicketCategory.GENERAL);
            list.getChildren().add(new HBox(10, new Label("Ticket:"), ticketBox,
                    UiUtil.primary("Register for Selected Event", e -> registerSelected())));

            myRegs.getColumns().add(UiUtil.col("Reg. ID", Registration::getRegistrationId, 80));
            myRegs.getColumns().add(UiUtil.col("Event", Registration::getEventName, 190));
            myRegs.getColumns().add(UiUtil.col("Date", r -> r.getEvent().getDate(), 95));
            myRegs.getColumns().add(UiUtil.col("Ticket", Registration::getTicketCategory, 150));
            myRegs.getColumns().add(UiUtil.col("Amount (Rs.)", r -> String.format("%.2f", r.calculateAmount()), 95));
            myRegs.getColumns().add(UiUtil.col("Status", Registration::getStatus, 90));
            root.getChildren().addAll(list, UiUtil.card(UiUtil.title("My Registrations"), myRegs,
                    new HBox(10, UiUtil.button("Cancel Selected Registration", e -> cancelSelected()),
                            UiUtil.button("Show Confirmation", e -> showConfirmation(myRegs.getSelectionModel().getSelectedItem())))),
                    UiUtil.hint("Cancellation rule: registrations cannot be cancelled within "
                            + EventService.CANCELLATION_CUTOFF_DAYS + " day of the event."));
        }
        return root;
    }

    private void registerSelected() {
        Event e = eventTable.getSelectionModel().getSelectedItem();
        if (e == null) {
            UiUtil.error("No event selected", "Select an event in the table first.");
            return;
        }
        try {
            Registration r = events().registerEvent(user.getUserId(), e.getEventId(), ticketBox.getValue());
            refresh();
            showConfirmation(r);
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        }
    }

    /** Registration confirmation displayed in the JavaFX interface. */
    private void showConfirmation(Registration r) {
        if (r == null) {
            UiUtil.error("No registration selected", "Select one of your registrations.");
            return;
        }
        TextArea text = new TextArea(r.getConfirmationText() + "\nStatus          : " + r.getStatus());
        text.setEditable(false);
        text.getStyleClass().add("mono");
        text.setPrefRowCount(9);
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("Registration Confirmation");
        a.setHeaderText(r.isActive() ? "You're registered!" : "Registration cancelled");
        a.getDialogPane().setContent(text);
        a.showAndWait();
    }

    private void cancelSelected() {
        Registration r = myRegs.getSelectionModel().getSelectedItem();
        if (r == null) {
            UiUtil.error("No registration selected", "Select a registration to cancel.");
            return;
        }
        if (!r.isActive()) {
            UiUtil.error("Already cancelled", "This registration is already cancelled.");
            return;
        }
        if (!UiUtil.confirm("Cancel registration", "Cancel your registration for " + r.getEventName() + "?")) {
            return;
        }
        try {
            events().cancelRegistration(user.getUserId(), r.getEventId());
            UiUtil.info("Registration cancelled", "Your seat for " + r.getEventName() + " has been released.");
            refresh();
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        }
    }

    private void createEvent() {
        try {
            Event e = new Event(nameField.getText().trim(), categoryBox.getValue(), venueField.getText().trim(),
                    datePicker.getValue(), Validator.parseTime(timeField.getText()),
                    Validator.parseInt(capacityField.getText(), "Capacity", -100000, 100000),
                    Validator.parseDouble(feeField.getText(), "Fee", -1e9, 1e9));
            events().createEvent(e, user);   // service validates date, capacity, fee
            UiUtil.info("Event created", e.getEventId() + " - " + e.getName() + " on " + e.getDate() + " at "
                    + e.getTime() + "\nCapacity: " + e.getCapacity() + "   Fee: Rs. " + e.getFee());
            for (TextField f : new TextField[]{nameField, venueField, timeField, capacityField, feeField}) {
                f.clear();
            }
            datePicker.setValue(null);
            categoryBox.setValue(null);
            refresh();
            eventTable.getSelectionModel().select(e);
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        }
    }

    private void loadEventRegistrations() {
        if (!isOrganiser()) {
            return;
        }
        Event e = eventTable.getSelectionModel().getSelectedItem();
        if (e == null) {
            eventRegs.getItems().clear();
            occupancyBar.setProgress(0);
            occupancyLabel.setText("Select an event");
            return;
        }
        eventRegs.getItems().setAll(events().getRegistrationsForEvent(e.getEventId()));
        occupancyBar.setProgress(e.getOccupancy());
        occupancyLabel.setText(String.format("%s: %d of %d seats filled (%.0f%%), %d available",
                e.getName(), e.getRegisteredCount(), e.getCapacity(), e.getOccupancy() * 100, e.getAvailableSeats()));
    }

    @Override
    public void refresh() {
        Event selected = eventTable.getSelectionModel().getSelectedItem();
        List<Event> list = events().search(searchField.getText());
        if (upcomingOnly.isSelected()) {
            list.removeIf(e -> !e.isUpcoming(LocalDate.now()));
        }
        eventTable.getItems().setAll(list);
        if (selected != null && list.contains(selected)) {
            eventTable.getSelectionModel().select(selected);
        }
        eventTable.refresh();
        if (isOrganiser()) {
            loadEventRegistrations();
        } else {
            myRegs.getItems().setAll(events().getRegistrationsForParticipant(user.getUserId()));
        }
    }
}
