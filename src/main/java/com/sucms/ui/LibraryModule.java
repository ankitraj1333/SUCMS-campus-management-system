package com.sucms.ui;

import com.sucms.exceptions.SucmsException;
import com.sucms.model.Book;
import com.sucms.model.IssueRecord;
import com.sucms.model.LibraryMember;
import com.sucms.model.Role;
import com.sucms.model.User;
import com.sucms.service.CampusSystem;
import com.sucms.service.LibraryService;
import com.sucms.util.Validator;
import java.time.LocalDate;
import java.util.List;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Library screen.
 * Librarian/Admin: add/update/remove books, issue and return, see overdue list.
 * Student/Faculty: search books and see their borrowed books and fines.
 */
public class LibraryModule extends ModuleView {

    private static final String ALL = "All books";
    private static final String AVAILABLE = "Available only";
    private static final String ISSUED_ONLY = "Fully issued only";

    private static final String ACTIVE = "Currently issued";
    private static final String OVERDUE = "Overdue";
    private static final String RETURNED = "Returned";
    private static final String ALL_ISSUES = "All issue records";

    private final TableView<Book> bookTable = UiUtil.table(250, "No books found");
    private final TextField searchField = UiUtil.field("Search ISBN, title, author or category...");
    private final ComboBox<String> bookFilter = new ComboBox<>();

    private final TableView<IssueRecord> issueTable = UiUtil.table(220, "No records");
    private final ComboBox<String> issueFilter = new ComboBox<>();
    private final Label issueSummary = new Label();

    // librarian form
    private final TextField isbnField = UiUtil.field("10 or 13 digits");
    private final TextField titleField = UiUtil.field("Title");
    private final TextField authorField = UiUtil.field("Author");
    private final TextField categoryField = UiUtil.field("e.g. Programming");
    private final TextField rackField = UiUtil.field("e.g. R1-A");
    private final TextField priceField = UiUtil.field("Rs.");
    private final TextField copiesField = UiUtil.field("1 or more");
    private final ComboBox<LibraryMember> memberBox = new ComboBox<>();
    private final DatePicker issueDate = new DatePicker(LocalDate.now());
    private final DatePicker returnDate = new DatePicker(LocalDate.now());

    public LibraryModule(CampusSystem system, User user) {
        super(system, user);
    }

    @Override
    public String getTitle() {
        return "Library";
    }

    private LibraryService library() {
        return system.getLibraryService();
    }

    private boolean isStaff() {
        return is(Role.LIBRARIAN, Role.ADMINISTRATOR);
    }

    @Override
    protected Node build() {
        bookTable.getColumns().add(UiUtil.col("ISBN", Book::getIsbn, 115));
        bookTable.getColumns().add(UiUtil.col("Title", Book::getTitle, 220));
        bookTable.getColumns().add(UiUtil.col("Author", Book::getAuthor, 160));
        bookTable.getColumns().add(UiUtil.col("Category", Book::getCategory, 140));
        bookTable.getColumns().add(UiUtil.col("Rack", Book::getRackNumber, 60));
        bookTable.getColumns().add(UiUtil.col("Price (Rs.)", b -> String.format("%.2f", b.getPrice()), 85));
        bookTable.getColumns().add(UiUtil.col("Available / Total", Book::getCopiesText, 120));
        bookTable.getColumns().add(UiUtil.col("Status", Book::getStatus, 90));

        bookFilter.getItems().addAll(ALL, AVAILABLE, ISSUED_ONLY);
        bookFilter.setValue(ALL);
        bookFilter.setOnAction(e -> refresh());
        searchField.textProperty().addListener((o, a, b) -> refresh());
        HBox.setHgrow(searchField, Priority.ALWAYS);

        issueTable.getColumns().add(UiUtil.col("Issue ID", IssueRecord::getIssueId, 75));
        issueTable.getColumns().add(UiUtil.col("Title", IssueRecord::getBookTitle, 200));
        if (isStaff()) {
            issueTable.getColumns().add(UiUtil.col("Member", r -> r.getMemberName() + " (" + r.getMemberId() + ")", 180));
        }
        issueTable.getColumns().add(UiUtil.col("Issued", IssueRecord::getIssueDate, 95));
        issueTable.getColumns().add(UiUtil.col("Due", IssueRecord::getDueDate, 95));
        issueTable.getColumns().add(UiUtil.col("Returned", r -> r.getReturnDate() == null ? "-" : r.getReturnDate().toString(), 95));
        issueTable.getColumns().add(UiUtil.col("Status", IssueRecord::getStatus, 80));
        issueTable.getColumns().add(UiUtil.col("Fine (Rs.)", r -> String.format("%.2f",
                r.isReturned() ? r.getFineCharged() : library().calculateFine(r, LocalDate.now())), 80));
        // highlight overdue rows in red
        issueTable.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(IssueRecord item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("overdue-row");
                if (!empty && item != null && item.isOverdue(LocalDate.now())) {
                    getStyleClass().add("overdue-row");
                }
            }
        });

        VBox root = new VBox(16);
        root.setPadding(new Insets(16));
        VBox books = UiUtil.card(UiUtil.title("Book Catalogue"), new HBox(10, searchField, bookFilter), bookTable);

        if (isStaff()) {
            bookTable.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> fillForm(b));

            GridPane form = UiUtil.form();
            UiUtil.row(form, 0, "ISBN", isbnField);
            UiUtil.row(form, 1, "Title", titleField);
            UiUtil.row(form, 2, "Author", authorField);
            UiUtil.row(form, 3, "Category", categoryField);
            UiUtil.row(form, 4, "Rack no.", rackField);
            UiUtil.row(form, 5, "Price (Rs.)", priceField);
            UiUtil.row(form, 6, "Total copies", copiesField);
            VBox bookForm = UiUtil.card(UiUtil.title("Add / Update Book"), form,
                    new HBox(8, UiUtil.primary("Add", e -> addBook()), UiUtil.button("Update", e -> updateBook()),
                            UiUtil.button("Remove", e -> removeBook()), UiUtil.button("Clear", e -> fillForm(null))));
            bookForm.setMinWidth(360);
            HBox.setHgrow(books, Priority.ALWAYS);

            memberBox.setPromptText("Select student / faculty");
            memberBox.setPrefWidth(240);
            GridPane issueForm = UiUtil.form();
            UiUtil.row(issueForm, 0, "Member", memberBox);
            UiUtil.row(issueForm, 1, "Issue date", issueDate);
            VBox issueCard = UiUtil.card(UiUtil.title("Issue Book"),
                    UiUtil.hint("1. Select a book in the catalogue  2. choose the member  3. click Issue. "
                            + "(Back-dating is allowed to demonstrate overdue fines.)"),
                    issueForm, UiUtil.primary("Issue Selected Book", e -> issueBook()));

            issueFilter.getItems().addAll(ACTIVE, OVERDUE, RETURNED, ALL_ISSUES);
            issueFilter.setValue(ACTIVE);
            issueFilter.setOnAction(e -> refresh());
            HBox.setHgrow(issueTable, Priority.ALWAYS);
            VBox issues = UiUtil.card(UiUtil.title("Issue / Return"), new HBox(10, new Label("Show:"), issueFilter, issueSummary),
                    issueTable,
                    new HBox(10, new Label("Return date:"), returnDate,
                            UiUtil.primary("Return Selected Book", e -> returnBook())),
                    UiUtil.hint(String.format("Fine: Rs. %.0f per day after the due date. Students may keep a book 14 days, "
                            + "faculty 30 days.", LibraryService.FINE_PER_DAY)));
            HBox.setHgrow(issues, Priority.ALWAYS);

            root.getChildren().addAll(new HBox(16, books, bookForm), new HBox(16, issues, issueCard));
        } else {
            LibraryMember m = (LibraryMember) user;
            VBox mine = UiUtil.card(UiUtil.title("My Borrowed Books"), issueTable, issueSummary,
                    UiUtil.hint(String.format("You may borrow up to %d books for %d days. Overdue fine: Rs. %.0f per day. "
                                    + "Books are issued at the library counter by the librarian.",
                            m.getMaxBooksAllowed(), m.getLoanPeriodDays(), LibraryService.FINE_PER_DAY)));
            root.getChildren().addAll(books, mine);
        }
        return root;
    }

    private void fillForm(Book b) {
        if (b == null) {
            for (TextField f : new TextField[]{isbnField, titleField, authorField, categoryField, rackField,
                    priceField, copiesField}) {
                f.clear();
            }
            isbnField.setEditable(true);
            return;
        }
        isbnField.setText(b.getIsbn());
        isbnField.setEditable(false);   // ISBN identifies the book, so it cannot be edited
        titleField.setText(b.getTitle());
        authorField.setText(b.getAuthor());
        categoryField.setText(b.getCategory());
        rackField.setText(b.getRackNumber());
        priceField.setText(String.valueOf(b.getPrice()));
        copiesField.setText(String.valueOf(b.getTotalCopies()));
    }

    private void addBook() {
        try {
            Book b = new Book(isbnField.getText(), titleField.getText(), authorField.getText(),
                    categoryField.getText().isBlank() ? "General" : categoryField.getText().trim(),
                    rackField.getText().isBlank() ? "-" : rackField.getText().trim(),
                    Validator.parseDouble(priceField.getText(), "Price", -1e9, 1e9),
                    Validator.parseInt(copiesField.getText(), "Copies", -100000, 100000));
            library().addBook(b, user);
            UiUtil.info("Book added", "'" + b.getTitle() + "' added with " + b.getTotalCopies() + " copies.");
            fillForm(null);
            refresh();
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        }
    }

    private void updateBook() {
        Book selected = bookTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiUtil.error("No book selected", "Select the book to update in the catalogue.");
            return;
        }
        try {
            library().updateBook(selected.getIsbn(), titleField.getText(), authorField.getText(), categoryField.getText(),
                    rackField.getText(), Validator.parseDouble(priceField.getText(), "Price", -1e9, 1e9),
                    Validator.parseInt(copiesField.getText(), "Copies", -100000, 100000), user);
            UiUtil.info("Book updated", "'" + selected.getTitle() + "' was updated.");
            refresh();
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        }
    }

    private void removeBook() {
        Book selected = bookTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiUtil.error("No book selected", "Select the book to remove.");
            return;
        }
        if (!UiUtil.confirm("Remove book", "Remove '" + selected.getTitle() + "' from the library?")) {
            return;
        }
        try {
            library().removeBook(selected.getIsbn(), user);
            fillForm(null);
            refresh();
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        }
    }

    private void issueBook() {
        Book book = bookTable.getSelectionModel().getSelectedItem();
        LibraryMember member = memberBox.getValue();
        if (book == null || member == null) {
            UiUtil.error("Incomplete selection", "Select a book in the catalogue AND a member.");
            return;
        }
        try {
            IssueRecord r = library().issueBook(book.getIsbn(), member.getUserId(), issueDate.getValue(), user);
            UiUtil.info("Book issued", String.format("Issue ID: %s%nBook: %s%nMember: %s%nDue date: %s",
                    r.getIssueId(), r.getBookTitle(), r.getMemberName(), r.getDueDate()));
            issueDate.setValue(LocalDate.now());
            refresh();
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        }
    }

    private void returnBook() {
        IssueRecord r = issueTable.getSelectionModel().getSelectedItem();
        if (r == null) {
            UiUtil.error("No record selected", "Select an issue record to return.");
            return;
        }
        try {
            double fine = library().returnBook(r.getIssueId(), returnDate.getValue(), user);
            UiUtil.info("Book returned", String.format("'%s' returned by %s.%n%s", r.getBookTitle(), r.getMemberName(),
                    fine > 0 ? String.format("Overdue by %d day(s). Fine to collect: Rs. %.2f",
                            r.getDaysOverdue(returnDate.getValue()), fine) : "Returned on time. No fine."));
            returnDate.setValue(LocalDate.now());
            refresh();
        } catch (SucmsException ex) {
            UiUtil.showException(ex);
        }
    }

    @Override
    public void refresh() {
        Book selectedBook = bookTable.getSelectionModel().getSelectedItem();
        List<Book> books = library().search(searchField.getText());
        if (AVAILABLE.equals(bookFilter.getValue())) {
            books.removeIf(b -> !b.isAvailable());
        } else if (ISSUED_ONLY.equals(bookFilter.getValue())) {
            books.removeIf(Book::isAvailable);
        }
        bookTable.getItems().setAll(books);
        if (selectedBook != null && books.contains(selectedBook)) {
            bookTable.getSelectionModel().select(selectedBook);
        }
        bookTable.refresh();

        LocalDate today = LocalDate.now();
        List<IssueRecord> records;
        if (isStaff()) {
            String f = issueFilter.getValue();
            if (OVERDUE.equals(f)) {
                records = library().getOverdueRecords(today);
            } else if (ACTIVE.equals(f)) {
                records = library().getActiveIssues();
            } else {
                records = library().getAllIssueRecords();
                if (RETURNED.equals(f)) {
                    records.removeIf(r -> !r.isReturned());
                }
            }
            LibraryMember keep = memberBox.getValue();
            memberBox.getItems().setAll(system.getUserService().getUsersOfType(LibraryMember.class));
            memberBox.setValue(keep);
            issueSummary.setText(String.format("Issued: %d   Overdue: %d", library().getActiveIssues().size(),
                    library().getOverdueRecords(today).size()));
        } else {
            records = library().getIssuesForMember(user.getUserId());
            double due = 0;
            for (IssueRecord r : records) {
                if (!r.isReturned()) {
                    due += library().calculateFine(r, today);
                }
            }
            issueSummary.setText(String.format("Outstanding fine: Rs. %.2f", due));
        }
        issueTable.getItems().setAll(records);
        issueTable.refresh();
    }
}
