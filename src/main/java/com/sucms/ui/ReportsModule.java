package com.sucms.ui;

import com.sucms.model.NotificationType;
import com.sucms.model.Role;
import com.sucms.model.Student;
import com.sucms.model.User;
import com.sucms.service.CampusSystem;
import com.sucms.service.ReportType;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

/**
 * Reports screen. Reports are generated on a background thread (THREAD 2)
 * using a JavaFX Task, so the progress bar keeps moving and the window
 * stays responsive while the report is being built.
 */
public class ReportsModule extends ModuleView {

    private final ComboBox<ReportType> typeBox = new ComboBox<>();
    private final ComboBox<Student> studentBox = new ComboBox<>();
    private final Label studentLabel = new Label("Student:");
    private final Button generateButton = UiUtil.primary("Generate Report", e -> generate());
    private final Button saveButton = UiUtil.button("Save as .txt", e -> save());
    private final ProgressBar progress = new ProgressBar(0);
    private final Label status = new Label("Choose a report and click Generate.");
    private final TextArea output = new TextArea();

    public ReportsModule(CampusSystem system, User user) {
        super(system, user);
    }

    @Override
    public String getTitle() {
        return "Reports";
    }

    @Override
    protected Node build() {
        for (ReportType t : ReportType.values()) {
            if (t.isAllowedFor(user.getRole())) {
                typeBox.getItems().add(t);
            }
        }
        typeBox.getSelectionModel().selectFirst();
        typeBox.setOnAction(e -> updateStudentChooser());
        studentBox.setPromptText("Select student");
        updateStudentChooser();

        progress.setPrefWidth(260);
        output.setEditable(false);
        output.setPrefRowCount(26);
        output.getStyleClass().add("mono");
        saveButton.setDisable(true);

        VBox root = UiUtil.card(UiUtil.title("Reports"),
                new HBox(10, new Label("Report:"), typeBox, studentLabel, studentBox),
                new HBox(10, generateButton, saveButton, progress, status),
                output,
                UiUtil.hint("Reports run on a separate \"Report-Generator\" thread. Try switching tabs while it runs — "
                        + "the interface does not freeze."));
        VBox wrapper = new VBox(root);
        wrapper.setPadding(new Insets(16));
        return wrapper;
    }

    private void updateStudentChooser() {
        boolean needStudent = typeBox.getValue() == ReportType.STUDENT_ACADEMIC && user.getRole() != Role.STUDENT;
        studentBox.setVisible(needStudent);
        studentLabel.setVisible(needStudent);
    }

    /** Used by the screenshot tool. */
    void selectReport(ReportType type) {
        typeBox.setValue(type);
        updateStudentChooser();
    }

    void generate() {
        ReportType type = typeBox.getValue();
        if (type == null) {
            UiUtil.error("No report selected", "Choose a report type.");
            return;
        }
        String studentId = studentBox.getValue() == null ? null : studentBox.getValue().getUserId();
        if (type == ReportType.STUDENT_ACADEMIC && user.getRole() != Role.STUDENT && studentId == null) {
            UiUtil.error("No student selected", "Choose the student whose report you want.");
            return;
        }

        Task<String> task = new Task<>() {
            @Override
            protected String call() throws Exception {
                String[] steps = {"Collecting data...", "Processing records...", "Calculating totals...",
                        "Formatting report..."};
                for (int i = 0; i < steps.length; i++) {
                    updateMessage(steps[i]);
                    updateProgress(i, steps.length);
                    Thread.sleep(450);   // simulates a slow data-processing job
                }
                String report = system.getReportGenerator().generate(type, user, studentId);
                updateProgress(1, 1);
                updateMessage("Report ready.");
                return report;
            }
        };

        progress.progressProperty().bind(task.progressProperty());
        status.textProperty().bind(task.messageProperty());
        generateButton.disableProperty().bind(task.runningProperty());

        // these handlers run on the JavaFX Application Thread
        task.setOnSucceeded(e -> {
            unbind();
            output.setText(task.getValue());
            saveButton.setDisable(false);
            system.getNotificationService().sendNotification(user.getUserId(), type + " generated.",
                    NotificationType.REPORT);
        });
        task.setOnFailed(e -> {
            unbind();
            status.setText("Report failed.");
            Throwable ex = task.getException();
            UiUtil.error("Report could not be generated", ex == null ? "Unknown error" : ex.getMessage());
        });

        Thread worker = new Thread(task, "Report-Generator");
        worker.setDaemon(true);
        worker.start();
    }

    private void unbind() {
        progress.progressProperty().unbind();
        status.textProperty().unbind();
        generateButton.disableProperty().unbind();
    }

    private void save() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save report");
        chooser.setInitialFileName(typeBox.getValue().name().toLowerCase() + "_report.txt");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text files", "*.txt"));
        File file = chooser.showSaveDialog(output.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            Files.writeString(file.toPath(), output.getText());
            UiUtil.info("Report saved", "Saved to " + file.getAbsolutePath());
        } catch (IOException ex) {
            UiUtil.error("Could not save report", ex.getMessage());
        }
    }

    @Override
    public void refresh() {
        Student keep = studentBox.getValue();
        studentBox.getItems().setAll(system.getUserService().getUsersOfType(Student.class));
        studentBox.setValue(keep);
    }
}
