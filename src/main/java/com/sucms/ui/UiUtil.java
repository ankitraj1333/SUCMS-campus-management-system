package com.sucms.ui;

import java.util.function.Function;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Small helpers so that GUI classes stay short and consistent. */
public final class UiUtil {

    private UiUtil() {
    }

    // ------------------------------------------------------------ dialogs

    public static void info(String header, String message) {
        show(Alert.AlertType.INFORMATION, "Success", header, message);
    }

    public static void error(String header, String message) {
        show(Alert.AlertType.ERROR, "Error", header, message);
    }

    public static boolean confirm(String header, String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        a.setTitle("Please confirm");
        a.setHeaderText(header);
        a.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    /** Shows an exception as a friendly dialog, e.g. "Event Full" + message. */
    public static void showException(Exception e) {
        String name = e.getClass().getSimpleName().replace("Exception", "");
        String header = name.replaceAll("([a-z])([A-Z])", "$1 $2");
        error(header.isBlank() ? "Error" : header, e.getMessage());
    }

    private static void show(Alert.AlertType type, String title, String header, String message) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setHeaderText(header);
        a.setContentText(message);
        a.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        a.showAndWait();
    }

    // ------------------------------------------------------------ controls

    /** Creates a table column whose value comes from a getter, e.g. col("Title", Book::getTitle, 200). */
    public static <S, T> TableColumn<S, T> col(String title, Function<S, T> getter, double width) {
        TableColumn<S, T> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(getter.apply(cd.getValue())));
        c.setPrefWidth(width);
        return c;
    }

    public static <S> TableView<S> table(double height, String placeholder) {
        TableView<S> t = new TableView<>();
        t.setPrefHeight(height);
        t.setPlaceholder(new Label(placeholder));
        return t;
    }

    public static Label title(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("section-title");
        return l;
    }

    public static Label hint(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("hint");
        l.setWrapText(true);
        return l;
    }

    public static TextField field(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        return f;
    }

    public static Button button(String text, EventHandler<ActionEvent> handler) {
        Button b = new Button(text);
        b.setOnAction(handler);
        return b;
    }

    public static Button primary(String text, EventHandler<ActionEvent> handler) {
        Button b = button(text, handler);
        b.getStyleClass().add("primary");
        return b;
    }

    public static GridPane form() {
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(8);
        return g;
    }

    public static void row(GridPane g, int row, String label, Node field) {
        Label l = new Label(label);
        l.setMinWidth(Region.USE_PREF_SIZE);
        g.add(l, 0, row);
        g.add(field, 1, row);
    }

    public static VBox card(Node... children) {
        VBox box = new VBox(10, children);
        box.getStyleClass().add("card");
        return box;
    }
}
