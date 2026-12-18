package com.sucms.ui;

import com.sucms.exceptions.SucmsException;
import com.sucms.model.AcademicRecord;
import com.sucms.model.Course;
import com.sucms.model.Faculty;
import com.sucms.model.Role;
import com.sucms.model.Student;
import com.sucms.model.User;
import com.sucms.service.AcademicService;
import com.sucms.service.CampusSystem;
import com.sucms.util.Validator;
import java.util.List;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Courses and academic records.
 * Student: register/drop courses and view marks. Faculty/Admin: add courses and enter marks.
 */
public class AcademicsModule extends ModuleView {

    private final TableView<Course> courseTable = UiUtil.table(240, "No courses");
    private final TextField searchField = UiUtil.field("Search code, name or instructor...");
    private final CheckBox mineOnly = new CheckBox("Only courses I teach");

    // student
    private final TableView<AcademicRecord> myRecords = UiUtil.table(200, "You have not registered for any course");
    private final Label recordSummary = new Label();

    // faculty / admin
    private final TableView<AcademicRecord> courseRecords = UiUtil.table(200, "Select a course to see its students");
    private final Label courseRecordsTitle = UiUtil.title("Enter Marks");
    private final TextField marksField = UiUtil.field("0 - 100");
    private final TextField codeField = UiUtil.field("e.g. CS310");
    private final TextField nameField = UiUtil.field("Course name");
    private final TextField creditsField = UiUtil.field("1 - 6");
    private final TextField capacityField = UiUtil.field("e.g. 60");
    private final TextField minSemField = UiUtil.field("1 - 8");
    private final ComboBox<Faculty> instructorBox = new ComboBox<>();

    public AcademicsModule(CampusSystem system, User user) {
        super(system, user);
    }

    @Override
    public String getTitle() {
        return "Academics";
    }

    private AcademicService academics() {
        return system.getAcademicService();
    }

    @Override
    protected Node build() {
        courseTable.getColumns().add(UiUtil.col("Code", Course::getCourseCode, 70));
        courseTable.getColumns().add(UiUtil.col("Course Name", Course::getCourseName, 220));
        courseTable.getColumns().add(UiUtil.col("Credits", Course::getCredits, 60));
        courseTable.getColumns().add(UiUtil.col("Instructor", Course::getInstructorName, 150));
        courseTable.getColumns().add(UiUtil.col("Enrolled / Capacity", Course::getSeatsText, 130));
        courseTable.getColumns().add(UiUtil.col("Seats Left", Course::getAvailableSeats, 80));
        courseTable.getColumns().add(UiUtil.col("Min. Sem", Course::getMinSemester, 70));

        searchField.textProperty().addListener((o, a, b) -> refresh());
        HBox.setHgrow(searchField, Priority.ALWAYS);
        mineOnly.setOnAction(e -> refresh());
        courseTable.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> loadCourseRecords());

        VBox courses = UiUtil.card(UiUtil.title("Course Catalogue"), new HBox(10, searchField), courseTable);
        VBox root = new VBox(16);
        root.setPadding(new Insets(16));

        if (is(Role.STUDENT)) {
            courses.getChildren().add(new HBox(10,
                    UiUtil.primary("Register for Selected Course", e -> registerSelected()),
                    UiUtil.button("Drop Selected Course", e -> dropSelected())));
            courses.getChildren().add(UiUtil.hint("Rules: course must have free seats, your semester must be at least "
                    + "the minimum semester, and the total may not exceed " + AcademicService.MAX_CREDITS + " credits."));

            myRecords.getColumns().add(UiUtil.col("Code", AcademicRecord::getCourseCode, 70));
            myRecords.getColumns().add(UiUtil.col("Course", AcademicRecord::getCourseName, 240));
            myRecords.getColumns().add(UiUtil.col("Credits", AcademicRecord::getCredits, 70));
            myRecords.getColumns().add(UiUtil.col("Marks", AcademicRecord::getMarksText, 70));
            myRecords.getColumns().add(UiUtil.col("Grade", AcademicRecord::getGrade, 60));
            recordSummary.getStyleClass().add("big-number");
            root.getChildren().addAll(courses, UiUtil.card(UiUtil.title("My Academic Record"), myRecords, recordSummary));
        } else {
            if (is(Role.FACULTY)) {
                courses.getChildren().add(1, mineOnly);
            }
            courseRecords.getColumns().add(UiUtil.col("Student ID", AcademicRecord::getStudentId, 90));
            courseRecords.getColumns().add(UiUtil.col("Name", AcademicRecord::getStudentName, 180));
            courseRecords.getColumns().add(UiUtil.col("Marks", AcademicRecord::getMarksText, 70));
            courseRecords.getColumns().add(UiUtil.col("Grade", AcademicRecord::getGrade, 60));
            courseRecords.getSelectionModel().selectedItemProperty().addListener((o, a, r) ->
                    marksField.setText(r != null && r.isGraded() ? r.getMarksText() : ""));
            marksField.setOnAction(e -> saveMarks());   // Enter key saves
            VBox marks = UiUtil.card(courseRecordsTitle, courseRecords,
                    new HBox(10, new Label("Marks:"), marksField, UiUtil.primary("Save Marks", e -> saveMarks())),
                    UiUtil.hint("Faculty can only enter marks for courses they teach."));

            GridPane form = UiUtil.form();
            UiUtil.row(form, 0, "Course code", codeField);
            UiUtil.row(form, 1, "Course name", nameField);
            UiUtil.row(form, 2, "Credits", creditsField);
            UiUtil.row(form, 3, "Capacity", capacityField);
            UiUtil.row(form, 4, "Min. semester", minSemField);
            if (is(Role.ADMINISTRATOR)) {
                UiUtil.row(form, 5, "Instructor", instructorBox);
            }
            VBox add = UiUtil.card(UiUtil.title("Add Course"), form, UiUtil.primary("Add Course", e -> addCourse()));
            add.setMinWidth(340);
            HBox.setHgrow(marks, Priority.ALWAYS);
            root.getChildren().addAll(courses, new HBox(16, marks, add));
        }
        return root;
    }

    private void registerSelected() {
        Course c = courseTable.getSelectionModel().getSelectedItem();
        if (c == null) {
            UiUtil.error("No course selected", "Select a course in the table first.");
            return;
        }
        try {
            String message = academics().registerCourse(user.getUserId(), c.getCourseCode());
            UiUtil.info("Registration successful", message);
            refresh();
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        }
    }

    private void dropSelected() {
        Course c = courseTable.getSelectionModel().getSelectedItem();
        if (c == null) {
            AcademicRecord r = myRecords.getSelectionModel().getSelectedItem();
            c = r == null ? null : r.getCourse();
        }
        if (c == null) {
            UiUtil.error("No course selected", "Select a course to drop.");
            return;
        }
        if (!UiUtil.confirm("Drop course", "Drop " + c + "?")) {
            return;
        }
        try {
            academics().cancelRegistration(user.getUserId(), c.getCourseCode());
            UiUtil.info("Course dropped", "You are no longer registered for " + c + ".");
            refresh();
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        }
    }

    private void saveMarks() {
        Course c = courseTable.getSelectionModel().getSelectedItem();
        AcademicRecord r = courseRecords.getSelectionModel().getSelectedItem();
        if (c == null || r == null) {
            UiUtil.error("Nothing selected", "Select a course and then a student.");
            return;
        }
        try {
            double marks = Validator.parseDouble(marksField.getText(), "Marks", -1e9, 1e9);
            academics().enterMarks(r.getStudentId(), c.getCourseCode(), marks, user);
            loadCourseRecords();
            courseTable.refresh();
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        }
    }

    private void addCourse() {
        try {
            Course course = new Course(Validator.requireNonBlank(codeField.getText(), "Course code").toUpperCase(),
                    Validator.requireNonBlank(nameField.getText(), "Course name"),
                    Validator.parseInt(creditsField.getText(), "Credits", -1000, 1000),
                    Validator.parseInt(capacityField.getText(), "Capacity", -100000, 100000),
                    Validator.parseInt(minSemField.getText(), "Minimum semester", -100, 100),
                    instructorBox.getValue());
            academics().addCourse(course, user);   // service validates the ranges
            UiUtil.info("Course added", course + " was added.");
            for (TextField f : new TextField[]{codeField, nameField, creditsField, capacityField, minSemField}) {
                f.clear();
            }
            refresh();
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        }
    }

    private void loadCourseRecords() {
        Course c = courseTable.getSelectionModel().getSelectedItem();
        if (c == null) {
            courseRecords.getItems().clear();
            courseRecordsTitle.setText("Enter Marks");
            return;
        }
        courseRecordsTitle.setText("Enter Marks — " + c + " (" + c.getInstructorName() + ")");
        courseRecords.getItems().setAll(academics().getRecordsForCourse(c.getCourseCode()));
    }

    @Override
    public void refresh() {
        Course selected = courseTable.getSelectionModel().getSelectedItem();
        List<Course> list = academics().search(searchField.getText());
        if (mineOnly.isSelected()) {
            list.removeIf(c -> !c.getInstructorId().equalsIgnoreCase(user.getUserId()));
        }
        courseTable.getItems().setAll(list);
        if (selected != null && list.contains(selected)) {
            courseTable.getSelectionModel().select(selected);
        }
        courseTable.refresh();

        if (user instanceof Student s) {
            myRecords.getItems().setAll(s.getAcademicRecords());
            recordSummary.setText(String.format("Total credits: %d     Weighted average: %.2f%%     GPA: %.2f / 10",
                    s.getTotalCredits(), s.calculateAverage(), s.calculateGpa()));
        } else {
            Faculty keep = instructorBox.getValue();
            instructorBox.getItems().setAll(system.getUserService().getUsersOfType(Faculty.class));
            instructorBox.setValue(keep);
            loadCourseRecords();
        }
    }
}
