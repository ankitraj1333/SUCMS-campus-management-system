package com.sucms.service;

import com.sucms.exceptions.InvalidIdException;
import com.sucms.exceptions.SucmsException;
import com.sucms.exceptions.UnauthorizedActionException;
import com.sucms.model.Book;
import com.sucms.model.Event;
import com.sucms.model.IssueRecord;
import com.sucms.model.Notification;
import com.sucms.model.NotificationType;
import com.sucms.model.Registration;
import com.sucms.model.Role;
import com.sucms.model.Student;
import com.sucms.model.User;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Builds all text reports. Report logic lives here (not in GUI event handlers),
 * so it can be reused by the GUI, by tests and by the background report thread.
 */
public class ReportGenerator {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss");

    private final UserService users;
    private final AcademicService academics;
    private final LibraryService library;
    private final EventService events;
    private final NotificationService notifications;

    public ReportGenerator(UserService users, AcademicService academics, LibraryService library,
                           EventService events, NotificationService notifications) {
        this.users = users;
        this.academics = academics;
        this.library = library;
        this.events = events;
        this.notifications = notifications;
    }

    /**
     * Generates a report after checking permissions.
     *
     * @param studentId only used for STUDENT_ACADEMIC (students always get their own)
     */
    public String generate(ReportType type, User requestedBy, String studentId) throws SucmsException {
        if (!type.isAllowedFor(requestedBy.getRole())) {
            throw new UnauthorizedActionException(requestedBy.getRole() + " cannot generate the " + type + ".");
        }
        switch (type) {
            case STUDENT_ACADEMIC:
                String id = requestedBy.getRole() == Role.STUDENT ? requestedBy.getUserId() : studentId;
                return studentAcademicReport(id);
            case LIBRARY_BOOKS:
                return bookReport(LocalDate.now());
            case EVENT_OCCUPANCY:
                return eventReport();
            case USER_SUMMARY:
                return userSummaryReport();
            case NOTIFICATION_SUMMARY:
                return notificationSummary(requestedBy);
            default:
                throw new IllegalStateException("Unknown report " + type);
        }
    }

    public String studentAcademicReport(String studentId) throws InvalidIdException {
        User u = users.findById(studentId);
        if (!(u instanceof Student)) {
            throw new InvalidIdException(studentId + " is not a student.");
        }
        Student s = (Student) u;
        return header("STUDENT ACADEMIC REPORT")
                + String.format("Student   : %s (%s)%nRoll No   : %s%nDepartment: %s   Semester: %d%n%n",
                s.getName(), s.getUserId(), s.getRollNumber(), s.getDepartment(), s.getSemester())
                + s.displayRecord();
    }

    public String bookReport(LocalDate today) {
        StringBuilder sb = new StringBuilder(header("LIBRARY BOOK REPORT"));
        List<Book> all = library.getAllBooks();
        List<IssueRecord> active = library.getActiveIssues();
        List<IssueRecord> overdue = library.getOverdueRecords(today);

        sb.append(String.format("Titles: %d   Copies issued: %d   Overdue: %d   Fine rate: Rs. %.0f/day%n%n",
                all.size(), active.size(), overdue.size(), LibraryService.FINE_PER_DAY));

        sb.append("AVAILABLE BOOKS\n");
        sb.append(String.format("%-14s %-36s %-22s %9s%n", "ISBN", "Title", "Author", "Available"));
        for (Book b : library.getAvailableBooks()) {
            sb.append(String.format("%-14s %-36s %-22s %9s%n", b.getIsbn(), cut(b.getTitle(), 36),
                    cut(b.getAuthor(), 22), b.getCopiesText()));
        }
        sb.append("\nISSUED BOOKS\n");
        sb.append(String.format("%-7s %-30s %-20s %-11s %-11s%n", "Issue", "Title", "Member", "Issued", "Due"));
        for (IssueRecord r : active) {
            sb.append(String.format("%-7s %-30s %-20s %-11s %-11s%n", r.getIssueId(), cut(r.getBookTitle(), 30),
                    cut(r.getMemberName(), 20), r.getIssueDate(), r.getDueDate()));
        }
        sb.append("\nOVERDUE BOOKS\n");
        if (overdue.isEmpty()) {
            sb.append("None\n");
        }
        double totalFine = 0;
        for (IssueRecord r : overdue) {
            double fine = library.calculateFine(r, today);
            totalFine += fine;
            sb.append(String.format("%-7s %-30s %-20s %3d days  Rs. %8.2f%n", r.getIssueId(), cut(r.getBookTitle(), 30),
                    cut(r.getMemberName(), 20), r.getDaysOverdue(today), fine));
        }
        sb.append(String.format("%nTotal outstanding fines: Rs. %.2f%n", totalFine));
        return sb.toString();
    }

    public String eventReport() {
        StringBuilder sb = new StringBuilder(header("EVENT REGISTRATION & OCCUPANCY REPORT"));
        sb.append(String.format("%-6s %-26s %-16s %-11s %6s %6s %7s %10s%n",
                "ID", "Event", "Category", "Date", "Cap", "Reg", "Occup.", "Revenue"));
        double totalRevenue = 0;
        for (Event e : events.getAllEvents()) {
            double revenue = 0;
            for (Registration r : events.getRegistrationsForEvent(e.getEventId())) {
                revenue += r.calculateAmount(); // Payable interface
            }
            totalRevenue += revenue;
            sb.append(String.format("%-6s %-26s %-16s %-11s %6d %6d %6.0f%% %10.2f%n", e.getEventId(),
                    cut(e.getName(), 26), e.getCategory(), e.getDate(), e.getCapacity(), e.getRegisteredCount(),
                    e.getOccupancy() * 100, revenue));
        }
        sb.append(String.format("%nTotal registration revenue: Rs. %.2f%n", totalRevenue));
        return sb.toString();
    }

    public String userSummaryReport() {
        StringBuilder sb = new StringBuilder(header("USER / CATEGORY SUMMARY REPORT"));
        Map<Role, Integer> counts = users.countByRole();
        int total = 0;
        for (Map.Entry<Role, Integer> e : counts.entrySet()) {
            sb.append(String.format("%-20s : %d%n", e.getKey(), e.getValue()));
            total += e.getValue();
        }
        sb.append(String.format("%-20s : %d%n%n", "TOTAL USERS", total));
        sb.append(String.format("Courses: %d   Books: %d   Events: %d   Event registrations: %d%n%n",
                academics.getAllCourses().size(), library.getAllBooks().size(), events.getAllEvents().size(),
                events.getAllRegistrations().size()));
        sb.append("ALL USERS (displayProfile() called through a User reference)\n");
        for (User u : users.getAllUsers()) {
            sb.append("-".repeat(50)).append('\n').append(u.displayProfile());
        }
        return sb.toString();
    }

    public String notificationSummary(User user) {
        StringBuilder sb = new StringBuilder(header("NOTIFICATION / STATUS SUMMARY"));
        List<Notification> list = notifications.getNotificationsFor(user);
        Map<NotificationType, Integer> byType = new EnumMap<>(NotificationType.class);
        for (Notification n : list) {
            byType.merge(n.getType(), 1, Integer::sum);
        }
        sb.append("Background checker: ").append(notifications.isRunning() ? "RUNNING" : "STOPPED")
                .append(", checks performed: ").append(notifications.getChecksPerformed())
                .append(", last check: ")
                .append(notifications.getLastCheck() == null ? "never" : notifications.getLastCheck().format(TS))
                .append("\n\nNotifications by type:\n");
        for (Map.Entry<NotificationType, Integer> e : byType.entrySet()) {
            sb.append(String.format("  %-10s %d%n", e.getKey(), e.getValue()));
        }
        sb.append("\nLatest notifications:\n");
        for (int i = 0; i < Math.min(15, list.size()); i++) {
            sb.append("  ").append(list.get(i)).append('\n');
        }
        return sb.toString();
    }

    private String header(String title) {
        return "=".repeat(70) + "\n  SMART UNIVERSITY CAMPUS MANAGEMENT SYSTEM\n  " + title + "\n  Generated: "
                + LocalDateTime.now().format(TS) + "\n" + "=".repeat(70) + "\n\n";
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
