package com.sucms.tests;

import com.sucms.exceptions.BookUnavailableException;
import com.sucms.exceptions.CourseFullException;
import com.sucms.exceptions.DuplicateIdException;
import com.sucms.exceptions.DuplicateRegistrationException;
import com.sucms.exceptions.EventFullException;
import com.sucms.exceptions.InvalidIdException;
import com.sucms.exceptions.InvalidInputException;
import com.sucms.exceptions.UnauthorizedActionException;
import com.sucms.interfaces.Payable;
import com.sucms.interfaces.Registrable;
import com.sucms.interfaces.Searchable;
import com.sucms.model.Administrator;
import com.sucms.model.Book;
import com.sucms.model.Event;
import com.sucms.model.EventCategory;
import com.sucms.model.Faculty;
import com.sucms.model.IssueRecord;
import com.sucms.model.Registration;
import com.sucms.model.Role;
import com.sucms.model.Student;
import com.sucms.model.TicketCategory;
import com.sucms.model.User;
import com.sucms.service.CampusSystem;
import com.sucms.service.ReportType;
import com.sucms.util.SampleData;
import com.sucms.util.Validator;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Automated test cases for normal and exceptional situations.
 * <p>
 * No external test library is used (project rule), so this is a small
 * self-written test runner. In NetBeans: right-click this file -> Run File.
 * Every test runs on a fresh CampusSystem loaded with the sample data.
 */
public class SystemTests {

    @FunctionalInterface
    interface TestBody {
        void run(CampusSystem sys) throws Exception;
    }

    private static int passed;
    private static int failed;
    private static final List<String> failures = new ArrayList<>();

    public static void main(String[] args) {
        System.out.println("SUCMS automated test cases");
        System.out.println("=".repeat(90));

        // ---------- users & login ----------
        test("TC01", "Login with valid admin credentials", sys -> {
            User u = sys.getUserService().authenticate("A001", "admin123", Role.ADMINISTRATOR);
            check(u instanceof Administrator, "expected an Administrator object");
        });
        test("TC02", "Login with wrong password is rejected", sys ->
                expect(UnauthorizedActionException.class,
                        () -> sys.getUserService().authenticate("S101", "wrong", Role.STUDENT)));
        test("TC03", "Login with wrong role is rejected", sys ->
                expect(UnauthorizedActionException.class,
                        () -> sys.getUserService().authenticate("S101", "stu123", Role.LIBRARIAN)));
        test("TC04", "Login with unknown user ID is rejected", sys ->
                expect(InvalidIdException.class,
                        () -> sys.getUserService().authenticate("X999", "abc", Role.STUDENT)));
        test("TC05", "Add a new valid student and search for them", sys -> {
            sys.getUserService().addUser(new Student("S200", "Neha Joshi", "neha@sucms.edu", "9000000001",
                    "pw", "24CSE200", "Computer Science", 2));
            check(sys.getUserService().findById("s200").getName().equals("Neha Joshi"), "student not found");
            check(sys.getUserService().search("neha").size() == 1, "search by name failed");
        });
        test("TC06", "Duplicate user ID is rejected", sys ->
                expect(DuplicateIdException.class, () -> sys.getUserService().addUser(
                        new Student("S101", "Copy", "copy@sucms.edu", "9000000002", "pw", "X1", "CSE", 1))));
        test("TC07", "Invalid email / phone are rejected", sys -> {
            expect(InvalidInputException.class, () -> sys.getUserService().addUser(
                    new Student("S201", "Bad Email", "bad-email", "9000000003", "pw", "X2", "CSE", 1)));
            expect(InvalidInputException.class, () -> sys.getUserService().addUser(
                    new Student("S202", "Bad Phone", "ok@sucms.edu", "12345", "pw", "X3", "CSE", 1)));
        });
        test("TC08", "Runtime polymorphism: displayProfile() via User references", sys -> {
            ArrayList<User> users = new ArrayList<>(sys.getUserService().getAllUsers());
            int students = 0;
            int faculty = 0;
            for (User u : users) {               // u is a User reference...
                String profile = u.displayProfile(); // ...but the subclass method runs
                if (u instanceof Student) {
                    check(profile.contains("Roll Number"), "Student profile missing roll number");
                    students++;
                } else if (u instanceof Faculty) {
                    check(profile.contains("Designation"), "Faculty profile missing designation");
                    faculty++;
                }
            }
            check(students == 4 && faculty == 2, "unexpected user mix");
        });
        test("TC09", "Admin cannot remove own account; student cannot remove users", sys -> {
            User admin = sys.getUserService().findById("A001");
            User student = sys.getUserService().findById("S101");
            expect(UnauthorizedActionException.class, () -> sys.getUserService().removeUser("A001", admin));
            expect(UnauthorizedActionException.class, () -> sys.getUserService().removeUser("S102", student));
        });

        // ---------- academics ----------
        test("TC10", "Valid course registration", sys -> {
            sys.getAcademicService().registerCourse("S104", "EC210");
            check(sys.getAcademicService().isRegistered("S104", "EC210"), "not registered");
        });
        test("TC11", "Course full -> CourseFullException", sys ->
                expect(CourseFullException.class, () -> sys.getAcademicService().registerCourse("S103", "MA201")));
        test("TC12", "Duplicate course registration -> DuplicateRegistrationException", sys ->
                expect(DuplicateRegistrationException.class,
                        () -> sys.getAcademicService().registerCourse("S101", "CS201")));
        test("TC13", "Eligibility rule: semester 1 student cannot take CS301", sys ->
                expect(InvalidInputException.class, () -> sys.getAcademicService().registerCourse("S104", "CS301")));
        test("TC14", "Weighted average = (86x4 + 93x4 + 71x3) / 11 = 84.45", sys -> {
            Student s = (Student) sys.getUserService().findById("S101");
            check(Math.abs(s.calculateAverage() - 929.0 / 11) < 0.001, "average was " + s.calculateAverage());
            check(s.getTotalCredits() == 11, "credits were " + s.getTotalCredits());
        });
        test("TC15", "Marks above 100 are rejected", sys -> {
            User f1 = sys.getUserService().findById("F201");
            expect(InvalidInputException.class, () -> sys.getAcademicService().enterMarks("S102", "CS201", 120, f1));
        });
        test("TC16", "Faculty cannot grade a course they do not teach", sys -> {
            User f2 = sys.getUserService().findById("F202");
            expect(UnauthorizedActionException.class,
                    () -> sys.getAcademicService().enterMarks("S102", "CS201", 80, f2));
        });

        // ---------- library ----------
        test("TC17", "Search books by author and by title", sys -> {
            check(sys.getLibraryService().search("bloch").size() == 1, "author search");
            check(sys.getLibraryService().search("java").size() == 2, "title search");
            check(sys.getLibraryService().search("978-0132350884").size() == 1, "ISBN search");
        });
        test("TC18", "Issue a book: available copies decrease", sys -> {
            User lib = sys.getUserService().findById("L301");
            Book b = sys.getLibraryService().findById("9780134685991");
            int before = b.getAvailableCopies();
            sys.getLibraryService().issueBook("9780134685991", "S104", lib);
            check(b.getAvailableCopies() == before - 1, "copies not decreased");
        });
        test("TC19", "Issue unavailable book -> BookUnavailableException", sys -> {
            User lib = sys.getUserService().findById("L301");
            expect(BookUnavailableException.class,
                    () -> sys.getLibraryService().issueBook("9780132350884", "S104", lib));
        });
        test("TC20", "Issue to a non-member (librarian) -> InvalidIdException", sys -> {
            User lib = sys.getUserService().findById("L301");
            expect(InvalidIdException.class, () -> sys.getLibraryService().issueBook("9780134685991", "L301", lib));
        });
        test("TC21", "Return overdue book: 6 days late x Rs.5 = Rs.30 fine", sys -> {
            User lib = sys.getUserService().findById("L301");
            IssueRecord r = sys.getLibraryService().getIssuesForMember("S101").get(0);
            double fine = sys.getLibraryService().returnBook(r.getIssueId(), LocalDate.now(), lib);
            check(fine == 30.0, "fine was " + fine);
            check(r.isReturned(), "not marked returned");
        });
        test("TC22", "Student cannot add books (role check)", sys -> {
            User s = sys.getUserService().findById("S101");
            expect(UnauthorizedActionException.class, () -> sys.getLibraryService()
                    .addBook(new Book("9781234567897", "X", "Y", "Z", "R", 10, 1), s));
        });

        // ---------- events ----------
        test("TC23", "Create a valid event (ID generated automatically)", sys -> {
            User ec = sys.getUserService().findById("E401");
            Event e = sys.getEventService().createEvent(new Event("Robotics Expo", EventCategory.TECHNICAL,
                    "Main Hall", LocalDate.now().plusDays(30), LocalTime.of(10, 0), 40, 99), ec);
            check(e.getEventId() != null && e.getEventId().startsWith("EV"), "no event ID");
        });
        test("TC24", "Event in the past / negative capacity are rejected", sys -> {
            User ec = sys.getUserService().findById("E401");
            expect(InvalidInputException.class, () -> sys.getEventService().createEvent(new Event("Old",
                    EventCategory.SEMINAR, "Hall", LocalDate.now().minusDays(1), LocalTime.NOON, 10, 0), ec));
            expect(InvalidInputException.class, () -> sys.getEventService().createEvent(new Event("Neg",
                    EventCategory.SEMINAR, "Hall", LocalDate.now().plusDays(3), LocalTime.NOON, -5, 0), ec));
        });
        test("TC25", "Event full -> EventFullException", sys -> {
            String aiId = sys.getEventService().search("AI Workshop").get(0).getEventId();
            expect(EventFullException.class,
                    () -> sys.getEventService().registerEvent("S104", aiId, TicketCategory.GENERAL));
        });
        test("TC26", "Duplicate event registration -> DuplicateRegistrationException", sys -> {
            String id = sys.getEventService().search("Hackathon").get(0).getEventId();
            expect(DuplicateRegistrationException.class,
                    () -> sys.getEventService().registerEvent("S101", id, TicketCategory.GENERAL));
        });
        test("TC27", "Cancellation allowed early, refused 1 day before event", sys -> {
            Event fest = sys.getEventService().search("Cultural Fest").get(0);
            int before = fest.getRegisteredCount();
            sys.getEventService().cancelRegistration("S102", fest.getEventId());
            check(fest.getRegisteredCount() == before - 1, "count not decreased");

            User ec = sys.getUserService().findById("E401");
            Event tomorrow = sys.getEventService().createEvent(new Event("Quiz", EventCategory.COMPETITION,
                    "Hall", LocalDate.now().plusDays(1), LocalTime.NOON, 10, 0), ec);
            sys.getEventService().registerEvent("S104", tomorrow.getEventId(), TicketCategory.GENERAL);
            expect(InvalidInputException.class,
                    () -> sys.getEventService().cancelRegistration("S104", tomorrow.getEventId()));
        });
        test("TC28", "Payable interface: Early Bird ticket = 80% of Rs.200", sys -> {
            Registration reg = sys.getEventService().getRegistrationsForParticipant("S101").get(0);
            Payable p = reg; // interface reference
            check(p.calculateAmount() == 160.0, "amount was " + p.calculateAmount());
        });
        test("TC29", "Registrable / Searchable interface references", sys -> {
            Registrable courses = sys.getAcademicService();
            Registrable events = sys.getEventService();
            courses.register("S104", "EC210");
            String seminar = sys.getEventService().search("Research Methods").get(0).getEventId();
            events.register("S104", seminar);
            check(courses.isRegistered("S104", "EC210") && events.isRegistered("S104", seminar), "not registered");
            Searchable<Book> books = sys.getLibraryService();
            check(books.findById("9780262033848").getAuthor().contains("Cormen"), "searchable failed");
        });

        // ---------- threads, reports, validation ----------
        test("TC30", "Background check finds overdue books and does not repeat alerts", sys -> {
            int first = sys.getNotificationService().runChecks(sys.getLibraryService(), sys.getEventService(),
                    LocalDate.now());
            int second = sys.getNotificationService().runChecks(sys.getLibraryService(), sys.getEventService(),
                    LocalDate.now());
            check(first > 0, "no notifications created");
            check(second == 0, "duplicate alerts created: " + second);
        });
        test("TC31", "Thread safety: 60 threads race for 30 seats -> exactly 30 succeed", sys -> {
            User admin = sys.getUserService().findById("A001");
            Event e = sys.getEventService().createEvent(new Event("Race Test", EventCategory.SEMINAR, "Hall",
                    LocalDate.now().plusDays(5), LocalTime.NOON, 30, 0), admin);
            for (int i = 0; i < 60; i++) {
                sys.getUserService().addUser(new Student("T" + i, "Tester " + i, "t" + i + "@sucms.edu",
                        "9100000000", "pw", "TR" + i, "CSE", 1));
            }
            AtomicInteger ok = new AtomicInteger();
            List<Thread> threads = new ArrayList<>();
            for (int i = 0; i < 60; i++) {
                final String id = "T" + i;
                Thread t = new Thread(() -> {
                    try {
                        sys.getEventService().registerEvent(id, e.getEventId(), TicketCategory.GENERAL);
                        ok.incrementAndGet();
                    } catch (Exception ignored) {
                        // EventFullException expected for 30 of them
                    }
                });
                threads.add(t);
                t.start();
            }
            for (Thread t : threads) {
                t.join();
            }
            check(ok.get() == 30 && e.getRegisteredCount() == 30,
                    "successes=" + ok.get() + ", count=" + e.getRegisteredCount());
        });
        test("TC32", "Reports: admin gets user summary, student is refused", sys -> {
            User admin = sys.getUserService().findById("A001");
            User student = sys.getUserService().findById("S101");
            String r = sys.getReportGenerator().generate(ReportType.USER_SUMMARY, admin, null);
            check(r.contains("TOTAL USERS"), "summary missing");
            expect(UnauthorizedActionException.class,
                    () -> sys.getReportGenerator().generate(ReportType.USER_SUMMARY, student, null));
        });
        test("TC33", "Invalid time / number input is rejected", sys -> {
            expect(InvalidInputException.class, () -> Validator.parseTime("25:99"));
            expect(InvalidInputException.class, () -> Validator.parseInt("abc", "Capacity", 1, 100));
            check(Validator.parseTime("9:30").equals(LocalTime.of(9, 30)), "9:30 not parsed");
        });

        System.out.println("=".repeat(90));
        System.out.printf("RESULT: %d passed, %d failed, %d total%n", passed, failed, passed + failed);
        for (String f : failures) {
            System.out.println("  FAILED " + f);
        }
        System.exit(failed == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------- helpers

    private static void test(String id, String description, TestBody body) {
        CampusSystem sys = new CampusSystem();
        SampleData.load(sys);
        try {
            body.run(sys);
            passed++;
            System.out.printf("PASS  %s  %s%n", id, description);
        } catch (Throwable t) {
            failed++;
            failures.add(id + ": " + t.getMessage());
            System.out.printf("FAIL  %s  %s  -> %s%n", id, description, t.getMessage());
        }
    }

    @FunctionalInterface
    interface Action {
        void run() throws Exception;
    }

    /** Passes only if the action throws the expected exception type. */
    private static void expect(Class<? extends Exception> expected, Action action) {
        try {
            action.run();
        } catch (Exception e) {
            if (expected.isInstance(e)) {
                System.out.println("        expected " + expected.getSimpleName() + ": " + e.getMessage());
                return;
            }
            throw new AssertionError("expected " + expected.getSimpleName() + " but got "
                    + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        throw new AssertionError("expected " + expected.getSimpleName() + " but nothing was thrown");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
