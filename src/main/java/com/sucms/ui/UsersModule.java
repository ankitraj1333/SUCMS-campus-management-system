package com.sucms.ui;

import com.sucms.exceptions.InvalidInputException;
import com.sucms.exceptions.SucmsException;
import com.sucms.model.Administrator;
import com.sucms.model.EventCoordinator;
import com.sucms.model.Faculty;
import com.sucms.model.Librarian;
import com.sucms.model.Role;
import com.sucms.model.Student;
import com.sucms.model.User;
import com.sucms.service.CampusSystem;
import com.sucms.util.Validator;
import java.util.Map;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Administrator screen: create, search, view and remove users of all roles. */
public class UsersModule extends ModuleView {

    private final TableView<User> table = UiUtil.table(320, "No users found");
    private final TextField searchField = UiUtil.field("Search by ID or name...");
    private final TextArea details = new TextArea();
    private final Label summary = new Label();

    private final ComboBox<Role> roleBox = new ComboBox<>();
    private final TextField idField = UiUtil.field("e.g. S105");
    private final TextField nameField = UiUtil.field("Full name");
    private final TextField emailField = UiUtil.field("name@sucms.edu");
    private final TextField phoneField = UiUtil.field("10 digits");
    private final PasswordField passwordField = new PasswordField();
    private final Label extra1Label = new Label();
    private final Label extra2Label = new Label();
    private final Label extra3Label = new Label();
    private final TextField extra1 = new TextField();
    private final TextField extra2 = new TextField();
    private final TextField extra3 = new TextField();

    public UsersModule(CampusSystem system, User user) {
        super(system, user);
    }

    @Override
    public String getTitle() {
        return "Users";
    }

    @Override
    protected Node build() {
        table.getColumns().add(UiUtil.col("ID", User::getUserId, 70));
        table.getColumns().add(UiUtil.col("Name", User::getName, 170));
        table.getColumns().add(UiUtil.col("Role", User::getRole, 130));
        table.getColumns().add(UiUtil.col("Email", User::getEmail, 200));
        table.getColumns().add(UiUtil.col("Phone", User::getPhone, 100));
        table.getColumns().add(UiUtil.col("Class", u -> u.getClass().getSimpleName(), 120));

        // event handlers: live search + selection
        searchField.textProperty().addListener((o, a, b) -> refresh());
        table.getSelectionModel().selectedItemProperty().addListener((o, a, selected) ->
                details.setText(selected == null ? "" : selected.displayProfile()));   // polymorphic call

        details.setEditable(false);
        details.setPrefRowCount(9);
        details.getStyleClass().add("mono");

        VBox left = UiUtil.card(UiUtil.title("All Users"), searchField, table,
                new HBox(10, UiUtil.button("Remove Selected User", e -> removeSelected()), summary),
                UiUtil.hint("Selecting a row calls displayProfile() on a User reference — each subclass prints its own details."),
                details);
        HBox.setHgrow(left, Priority.ALWAYS);

        roleBox.getItems().addAll(Role.values());
        roleBox.setValue(Role.STUDENT);
        roleBox.setOnAction(e -> updateRoleFields());
        passwordField.setPromptText("Initial password");
        GridPane form = UiUtil.form();
        UiUtil.row(form, 0, "Role", roleBox);
        UiUtil.row(form, 1, "User ID", idField);
        UiUtil.row(form, 2, "Name", nameField);
        UiUtil.row(form, 3, "Email", emailField);
        UiUtil.row(form, 4, "Phone", phoneField);
        UiUtil.row(form, 5, "Password", passwordField);
        form.add(extra1Label, 0, 6);
        form.add(extra1, 1, 6);
        form.add(extra2Label, 0, 7);
        form.add(extra2, 1, 7);
        form.add(extra3Label, 0, 8);
        form.add(extra3, 1, 8);
        updateRoleFields();

        VBox right = UiUtil.card(UiUtil.title("Create User"), form,
                new HBox(10, UiUtil.primary("Create User", e -> createUser()), UiUtil.button("Clear", e -> clearForm())));
        right.setMinWidth(360);

        HBox root = new HBox(16, left, right);
        root.setPadding(new Insets(16));
        return root;
    }

    /** Changes the role-specific labels when a different role is chosen. */
    private void updateRoleFields() {
        Role r = roleBox.getValue();
        String[] labels = switch (r) {
            case STUDENT -> new String[]{"Roll number", "Department", "Semester (1-8)"};
            case FACULTY -> new String[]{"Employee ID", "Department", "Designation"};
            case LIBRARIAN -> new String[]{"Employee ID", "Shift", null};
            case EVENT_COORDINATOR -> new String[]{"Department", "Club name", null};
            case ADMINISTRATOR -> new String[]{"Office", null, null};
        };
        Label[] ls = {extra1Label, extra2Label, extra3Label};
        TextField[] fs = {extra1, extra2, extra3};
        for (int i = 0; i < 3; i++) {
            boolean used = labels[i] != null;
            ls[i].setText(used ? labels[i] : "");
            fs[i].setVisible(used);
            fs[i].setManaged(true);
            if (!used) {
                fs[i].clear();
            }
        }
    }

    private void createUser() {
        try {
            Role r = roleBox.getValue();
            String id = Validator.requireNonBlank(idField.getText(), "User ID").toUpperCase();
            String name = Validator.requireNonBlank(nameField.getText(), "Name");
            String email = emailField.getText().trim();
            String phone = phoneField.getText().trim();
            String pw = Validator.requireNonBlank(passwordField.getText(), "Password");
            String e1 = extra1.getText().trim();
            String e2 = extra2.getText().trim();
            String e3 = extra3.getText().trim();

            // the concrete subclass is chosen here, but addUser() only sees a User (polymorphism)
            User newUser = switch (r) {
                case STUDENT -> new Student(id, name, email, phone, pw,
                        Validator.requireNonBlank(e1, "Roll number"), Validator.requireNonBlank(e2, "Department"),
                        Validator.parseInt(e3, "Semester", 1, 8));
                case FACULTY -> new Faculty(id, name, email, phone, pw, Validator.requireNonBlank(e1, "Employee ID"),
                        Validator.requireNonBlank(e2, "Department"), Validator.requireNonBlank(e3, "Designation"));
                case LIBRARIAN -> new Librarian(id, name, email, phone, pw,
                        Validator.requireNonBlank(e1, "Employee ID"), e2.isEmpty() ? "Morning" : e2);
                case EVENT_COORDINATOR -> new EventCoordinator(id, name, email, phone, pw,
                        Validator.requireNonBlank(e1, "Department"), Validator.requireNonBlank(e2, "Club name"));
                case ADMINISTRATOR -> new Administrator(id, name, email, phone, pw, e1.isEmpty() ? "Admin Office" : e1);
            };
            system.getUserService().addUser(newUser);
            UiUtil.info("User created", newUser.getRole() + " " + newUser + " was added successfully.");
            clearForm();
            refresh();
            table.getSelectionModel().select(newUser);
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        } catch (IllegalArgumentException ex) {
            UiUtil.showException(new InvalidInputException(ex.getMessage()));
        }
    }

    private void removeSelected() {
        User selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiUtil.error("No user selected", "Select a user in the table first.");
            return;
        }
        if (!UiUtil.confirm("Remove user", "Remove " + selected + " (" + selected.getRole() + ")?")) {
            return;
        }
        try {
            system.getUserService().removeUser(selected.getUserId(), user);
            refresh();
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        }
    }

    private void clearForm() {
        for (TextField f : new TextField[]{idField, nameField, emailField, phoneField, extra1, extra2, extra3}) {
            f.clear();
        }
        passwordField.clear();
    }

    @Override
    public void refresh() {
        User selected = table.getSelectionModel().getSelectedItem();
        table.getItems().setAll(system.getUserService().search(searchField.getText()));
        if (selected != null && table.getItems().contains(selected)) {
            table.getSelectionModel().select(selected);
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Role, Integer> e : system.getUserService().countByRole().entrySet()) {
            sb.append(e.getKey()).append(": ").append(e.getValue()).append("   ");
        }
        summary.setText(sb.toString());
    }
}
