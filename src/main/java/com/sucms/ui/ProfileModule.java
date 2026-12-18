package com.sucms.ui;

import com.sucms.model.LibraryMember;
import com.sucms.model.Student;
import com.sucms.model.User;
import com.sucms.service.CampusSystem;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Shows the logged-in user's profile (polymorphic displayProfile()) and lets them change password. */
public class ProfileModule extends ModuleView {

    private final TextArea profileArea = new TextArea();
    private final Label stats = new Label();

    public ProfileModule(CampusSystem system, User user) {
        super(system, user);
    }

    @Override
    public String getTitle() {
        return "My Profile";
    }

    @Override
    protected Node build() {
        profileArea.setEditable(false);
        profileArea.setPrefRowCount(14);
        profileArea.getStyleClass().add("mono");

        Label note = UiUtil.hint("This text is produced by displayProfile(), called through a User reference. "
                + "The overridden version in " + user.getClass().getSimpleName() + " runs (runtime polymorphism).");

        VBox left = UiUtil.card(UiUtil.title("Profile"), profileArea, note, stats);
        HBox.setHgrow(left, Priority.ALWAYS);

        PasswordField oldPw = new PasswordField();
        PasswordField newPw = new PasswordField();
        PasswordField confirm = new PasswordField();
        GridPane form = UiUtil.form();
        UiUtil.row(form, 0, "Current password", oldPw);
        UiUtil.row(form, 1, "New password", newPw);
        UiUtil.row(form, 2, "Confirm password", confirm);
        VBox right = UiUtil.card(UiUtil.title("Change Password"), form, UiUtil.primary("Update Password", e -> {
            if (newPw.getText().length() < 4) {
                UiUtil.error("Invalid password", "New password must have at least 4 characters.");
            } else if (!newPw.getText().equals(confirm.getText())) {
                UiUtil.error("Passwords do not match", "Please re-type the new password.");
            } else {
                try {
                    user.changePassword(oldPw.getText(), newPw.getText());
                    UiUtil.info("Password changed", "Your password has been updated.");
                    oldPw.clear();
                    newPw.clear();
                    confirm.clear();
                } catch (IllegalArgumentException ex) {
                    UiUtil.error("Password not changed", ex.getMessage());
                }
            }
        }));
        right.setMinWidth(320);

        HBox root = new HBox(16, left, right);
        root.setPadding(new Insets(16));
        return root;
    }

    @Override
    public void refresh() {
        profileArea.setText(user.displayProfile());
        StringBuilder sb = new StringBuilder();
        if (user instanceof Student s) {
            sb.append(String.format("Courses: %d   Credits: %d   Weighted average: %.2f%%   GPA: %.2f%n",
                    s.getAcademicRecords().size(), s.getTotalCredits(), s.calculateAverage(), s.calculateGpa()));
        }
        if (user instanceof LibraryMember) {
            long active = system.getLibraryService().getIssuesForMember(user.getUserId()).stream()
                    .filter(r -> !r.isReturned()).count();
            sb.append("Books currently borrowed: ").append(active).append('\n');
            long events = system.getEventService().getRegistrationsForParticipant(user.getUserId()).stream()
                    .filter(r -> r.isActive()).count();
            sb.append("Active event registrations: ").append(events);
        }
        stats.setText(sb.toString());
    }
}
