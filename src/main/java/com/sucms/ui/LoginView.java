package com.sucms.ui;

import com.sucms.exceptions.SucmsException;
import com.sucms.model.Role;
import com.sucms.model.User;
import com.sucms.service.CampusSystem;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Login / role-selection screen. */
public class LoginView {

    private final CampusSystem system;
    private final Consumer<User> onLogin;

    private final ComboBox<Role> roleBox = new ComboBox<>();
    private final TextField idField = UiUtil.field("e.g. S101");
    private final PasswordField passwordField = new PasswordField();

    public LoginView(CampusSystem system, Consumer<User> onLogin) {
        this.system = system;
        this.onLogin = onLogin;
    }

    public Parent getView() {
        Label logo = new Label("SUCMS");
        logo.getStyleClass().add("logo");
        Label subtitle = new Label("Smart University Campus Management System");
        subtitle.getStyleClass().add("subtitle");

        roleBox.getItems().addAll(Role.values());
        roleBox.setPromptText("Select your role");
        roleBox.setMaxWidth(Double.MAX_VALUE);
        passwordField.setPromptText("Password");

        GridPane form = UiUtil.form();
        UiUtil.row(form, 0, "Role", roleBox);
        UiUtil.row(form, 1, "User ID", idField);
        UiUtil.row(form, 2, "Password", passwordField);
        roleBox.setPrefWidth(260);

        Button loginButton = UiUtil.primary("Login", e -> handleLogin());
        loginButton.setDefaultButton(true);   // Enter key triggers login
        loginButton.setMaxWidth(Double.MAX_VALUE);

        Hyperlink demo = new Hyperlink("Fill demo account for selected role");
        demo.setOnAction(e -> fillDemoAccount());

        Label accounts = UiUtil.hint("""
                Demo accounts (ID / password)
                Administrator  A001 / admin123
                Student        S101 / stu123   (also S102, S103, S104)
                Faculty        F201 / fac123   (also F202)
                Librarian      L301 / lib123
                Coordinator    E401 / evt123""");
        accounts.getStyleClass().add("mono");

        VBox card = new VBox(14, logo, subtitle, form, loginButton, demo, accounts);
        card.setAlignment(Pos.CENTER);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(480);
        card.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);

        StackPane root = new StackPane(card);
        root.getStyleClass().add("login-root");
        return root;
    }

    /** Event handler for the Login button. */
    private void handleLogin() {
        try {
            User user = system.getUserService().authenticate(idField.getText(), passwordField.getText(),
                    roleBox.getValue());
            onLogin.accept(user);
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
            passwordField.clear();
        }
    }

    private void fillDemoAccount() {
        Role role = roleBox.getValue();
        if (role == null) {
            UiUtil.error("No role selected", "Please select a role first.");
            return;
        }
        switch (role) {
            case STUDENT -> { idField.setText("S101"); passwordField.setText("stu123"); }
            case FACULTY -> { idField.setText("F201"); passwordField.setText("fac123"); }
            case LIBRARIAN -> { idField.setText("L301"); passwordField.setText("lib123"); }
            case EVENT_COORDINATOR -> { idField.setText("E401"); passwordField.setText("evt123"); }
            case ADMINISTRATOR -> { idField.setText("A001"); passwordField.setText("admin123"); }
        }
    }
}
