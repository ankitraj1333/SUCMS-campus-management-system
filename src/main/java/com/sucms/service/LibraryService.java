package com.sucms.service;

import com.sucms.exceptions.BookUnavailableException;
import com.sucms.exceptions.DuplicateIdException;
import com.sucms.exceptions.InvalidIdException;
import com.sucms.exceptions.InvalidInputException;
import com.sucms.exceptions.SucmsException;
import com.sucms.exceptions.UnauthorizedActionException;
import com.sucms.interfaces.Notifiable;
import com.sucms.interfaces.Searchable;
import com.sucms.model.Book;
import com.sucms.model.IssueRecord;
import com.sucms.model.LibraryMember;
import com.sucms.model.NotificationType;
import com.sucms.model.Role;
import com.sucms.model.User;
import com.sucms.util.Validator;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Books, issue / return and overdue fines. */
public class LibraryService implements Searchable<Book> {

    /** Predefined overdue fine in rupees per day. */
    public static final double FINE_PER_DAY = 5.0;

    private final DataStore store;
    private final UserService userService;
    private final Notifiable notifier;

    public LibraryService(DataStore store, UserService userService, Notifiable notifier) {
        this.store = store;
        this.userService = userService;
        this.notifier = notifier;
    }

    // ------------------------------------------------------------- book CRUD

    public void addBook(Book book, User performedBy)
            throws InvalidInputException, DuplicateIdException, UnauthorizedActionException {
        AccessControl.requireRole(performedBy, Role.LIBRARIAN, Role.ADMINISTRATOR);
        book.setIsbn(Validator.requireIsbn(book.getIsbn()));
        validateBookFields(book.getTitle(), book.getAuthor(), book.getPrice(), book.getTotalCopies());
        synchronized (store.lock) {
            for (Book b : store.books) {
                if (b.getIsbn().equals(book.getIsbn())) {
                    throw new DuplicateIdException("A book with ISBN " + book.getIsbn() + " already exists ('"
                            + b.getTitle() + "'). Update its copies instead.");
                }
            }
            store.books.add(book);
        }
    }

    public void updateBook(String isbn, String title, String author, String category, String rack,
                           double price, int totalCopies, User performedBy) throws SucmsException {
        AccessControl.requireRole(performedBy, Role.LIBRARIAN, Role.ADMINISTRATOR);
        validateBookFields(title, author, price, totalCopies);
        Book book = findById(isbn);
        synchronized (store.lock) {
            if (totalCopies < book.getIssuedCopies()) {
                throw new InvalidInputException("Total copies cannot be less than the "
                        + book.getIssuedCopies() + " copies currently issued.");
            }
            book.setTitle(title.trim());
            book.setAuthor(author.trim());
            book.setCategory(category == null || category.isBlank() ? "General" : category.trim());
            book.setRackNumber(rack == null || rack.isBlank() ? "-" : rack.trim());
            book.setPrice(price);
            book.setTotalCopies(totalCopies);
        }
    }

    public void removeBook(String isbn, User performedBy) throws SucmsException {
        AccessControl.requireRole(performedBy, Role.LIBRARIAN, Role.ADMINISTRATOR);
        Book book = findById(isbn);
        synchronized (store.lock) {
            if (book.getIssuedCopies() > 0) {
                throw new InvalidInputException("Cannot remove '" + book.getTitle() + "': "
                        + book.getIssuedCopies() + " cop(ies) are still issued.");
            }
            store.books.remove(book);
        }
    }

    private void validateBookFields(String title, String author, double price, int copies) throws InvalidInputException {
        Validator.requireNonBlank(title, "Title");
        Validator.requireNonBlank(author, "Author");
        Validator.requireRange(price, 0, 100000, "Price");
        Validator.requireRange(copies, 1, 1000, "Number of copies");
    }

    // ---------------------------------------------------------------- search

    @Override
    public Book findById(String isbn) throws InvalidIdException {
        if (isbn == null || isbn.isBlank()) {
            throw new InvalidIdException("Please select or enter an ISBN.");
        }
        String key = isbn.replace("-", "").trim();
        synchronized (store.lock) {
            for (Book b : store.books) {
                if (b.getIsbn().equals(key)) {
                    return b;
                }
            }
        }
        throw new InvalidIdException("No book found with ISBN '" + isbn.trim() + "'.");
    }

    /** Search by ISBN, title, author or category. */
    @Override
    public List<Book> search(String keyword) {
        String k = keyword == null ? "" : keyword.trim().toLowerCase();
        List<Book> result = new ArrayList<>();
        synchronized (store.lock) {
            for (Book b : store.books) {
                if (k.isEmpty() || b.getIsbn().contains(k.replace("-", ""))
                        || b.getTitle().toLowerCase().contains(k)
                        || b.getAuthor().toLowerCase().contains(k)
                        || b.getCategory().toLowerCase().contains(k)) {
                    result.add(b);
                }
            }
        }
        return result;
    }

    public List<Book> searchBook(String keyword) {
        return search(keyword);
    }

    // --------------------------------------------------------- issue / return

    public IssueRecord issueBook(String isbn, String memberId, User performedBy) throws SucmsException {
        return issueBook(isbn, memberId, LocalDate.now(), performedBy);
    }

    /** Issues one copy of a book to a student or faculty member. */
    public IssueRecord issueBook(String isbn, String memberId, LocalDate issueDate, User performedBy)
            throws SucmsException {
        AccessControl.requireRole(performedBy, Role.LIBRARIAN, Role.ADMINISTRATOR);
        if (issueDate == null || issueDate.isAfter(LocalDate.now())) {
            throw new InvalidInputException("Issue date cannot be empty or in the future.");
        }
        User user = userService.findById(memberId);
        if (!(user instanceof LibraryMember)) {
            throw new InvalidIdException(user.getUserId() + " (" + user.getRole()
                    + ") is not a library member. Only students and faculty can borrow books.");
        }
        LibraryMember member = (LibraryMember) user;
        Book book = findById(isbn);

        IssueRecord record;
        synchronized (store.lock) {
            int active = 0;
            for (IssueRecord r : store.issueRecords) {
                if (!r.isReturned() && r.getMemberId().equalsIgnoreCase(member.getUserId())) {
                    active++;
                    if (r.getIsbn().equals(book.getIsbn())) {
                        throw new InvalidInputException(member.getName() + " already has a copy of '"
                                + book.getTitle() + "'.");
                    }
                }
            }
            if (active >= member.getMaxBooksAllowed()) {
                throw new InvalidInputException(member.getName() + " has reached the borrowing limit of "
                        + member.getMaxBooksAllowed() + " books.");
            }
            book.issueCopy(); // throws BookUnavailableException
            record = new IssueRecord(store.nextIssueId(), book, member, issueDate);
            store.issueRecords.add(record);
        }
        notifier.sendNotification(member.getUserId(), "Book issued: '" + book.getTitle() + "'. Due on "
                + record.getDueDate() + ".", NotificationType.LIBRARY);
        return record;
    }

    public double returnBook(String issueId, User performedBy) throws SucmsException {
        return returnBook(issueId, LocalDate.now(), performedBy);
    }

    /** Returns a book and calculates the fine. */
    public double returnBook(String issueId, LocalDate returnDate, User performedBy) throws SucmsException {
        AccessControl.requireRole(performedBy, Role.LIBRARIAN, Role.ADMINISTRATOR);
        IssueRecord record = findIssueRecord(issueId);
        if (returnDate == null || returnDate.isBefore(record.getIssueDate())) {
            throw new InvalidInputException("Return date cannot be before the issue date (" + record.getIssueDate() + ").");
        }
        double fine;
        synchronized (store.lock) {
            if (record.isReturned()) {
                throw new InvalidInputException("Issue " + issueId + " has already been returned.");
            }
            fine = calculateFine(record, returnDate);
            record.markReturned(returnDate, fine);
            record.getBook().returnCopy();
        }
        String msg = "Book returned: '" + record.getBookTitle() + "'."
                + (fine > 0 ? String.format(" Overdue fine: Rs. %.2f", fine) : " No fine.");
        notifier.sendNotification(record.getMemberId(), msg, NotificationType.LIBRARY);
        return fine;
    }

    /** Fine = days overdue x FINE_PER_DAY. */
    public double calculateFine(IssueRecord record, LocalDate asOf) {
        return record.getDaysOverdue(asOf) * FINE_PER_DAY;
    }

    public IssueRecord findIssueRecord(String issueId) throws InvalidIdException {
        if (issueId == null || issueId.isBlank()) {
            throw new InvalidIdException("Please select an issue record.");
        }
        synchronized (store.lock) {
            for (IssueRecord r : store.issueRecords) {
                if (r.getIssueId().equalsIgnoreCase(issueId.trim())) {
                    return r;
                }
            }
        }
        throw new InvalidIdException("No issue record with ID '" + issueId + "'.");
    }

    // ---------------------------------------------------------------- lists

    public List<Book> getAllBooks() {
        return search("");
    }

    public List<Book> getAvailableBooks() {
        List<Book> result = new ArrayList<>();
        for (Book b : getAllBooks()) {
            if (b.isAvailable()) {
                result.add(b);
            }
        }
        return result;
    }

    public List<IssueRecord> getAllIssueRecords() {
        synchronized (store.lock) {
            return new ArrayList<>(store.issueRecords);
        }
    }

    /** Records not yet returned. */
    public List<IssueRecord> getActiveIssues() {
        List<IssueRecord> result = new ArrayList<>();
        for (IssueRecord r : getAllIssueRecords()) {
            if (!r.isReturned()) {
                result.add(r);
            }
        }
        return result;
    }

    public List<IssueRecord> getOverdueRecords(LocalDate asOf) {
        List<IssueRecord> result = new ArrayList<>();
        for (IssueRecord r : getAllIssueRecords()) {
            if (r.isOverdue(asOf)) {
                result.add(r);
            }
        }
        return result;
    }

    public List<IssueRecord> getIssuesForMember(String memberId) {
        List<IssueRecord> result = new ArrayList<>();
        for (IssueRecord r : getAllIssueRecords()) {
            if (r.getMemberId().equalsIgnoreCase(memberId)) {
                result.add(r);
            }
        }
        return result;
    }
}
