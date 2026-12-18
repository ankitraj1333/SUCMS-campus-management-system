package com.sucms.util;

import com.sucms.exceptions.SucmsException;
import com.sucms.interfaces.Notifiable;
import com.sucms.model.Administrator;
import com.sucms.model.Book;
import com.sucms.model.Course;
import com.sucms.model.Event;
import com.sucms.model.EventCategory;
import com.sucms.model.EventCoordinator;
import com.sucms.model.Faculty;
import com.sucms.model.Librarian;
import com.sucms.model.NotificationType;
import com.sucms.model.Student;
import com.sucms.model.TicketCategory;
import com.sucms.model.User;
import com.sucms.service.AcademicService;
import com.sucms.service.CampusSystem;
import com.sucms.service.EventService;
import com.sucms.service.LibraryService;
import com.sucms.service.UserService;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Demonstration data so every screen has something to show.
 * All data is created through the normal service methods, so it is validated
 * exactly like data entered in the GUI.
 */
public final class SampleData {

    private SampleData() {
    }

    public static void load(CampusSystem sys) {
        try {
            UserService us = sys.getUserService();
            Administrator admin = new Administrator("A001", "Dr. Meera Sharma", "meera.sharma@sucms.edu",
                    "9876500001", "admin123", "Registrar Office, Block A");
            Faculty f1 = new Faculty("F201", "Dr. Rajesh Kumar", "rajesh.kumar@sucms.edu", "9876500201",
                    "fac123", "EMP-CSE-07", "Computer Science", "Associate Professor");
            Faculty f2 = new Faculty("F202", "Prof. Anita Desai", "anita.desai@sucms.edu", "9876500202",
                    "fac123", "EMP-ECE-03", "Electronics", "Assistant Professor");
            Librarian lib = new Librarian("L301", "Suresh Nair", "suresh.nair@sucms.edu", "9876500301",
                    "lib123", "EMP-LIB-01", "Morning");
            EventCoordinator ec = new EventCoordinator("E401", "Kavya Iyer", "kavya.iyer@sucms.edu", "9876500401",
                    "evt123", "Student Affairs", "Tech & Culture Club");
            Student s1 = new Student("S101", "Aarav Patel", "aarav.patel@sucms.edu", "9876501101", "stu123",
                    "23CSE101", "Computer Science", 3);
            Student s2 = new Student("S102", "Diya Verma", "diya.verma@sucms.edu", "9876501102", "stu123",
                    "23CSE102", "Computer Science", 3);
            Student s3 = new Student("S103", "Rohan Gupta", "rohan.gupta@sucms.edu", "9876501103", "stu123",
                    "22ECE045", "Electronics", 5);
            Student s4 = new Student("S104", "Isha Reddy", "isha.reddy@sucms.edu", "9876501104", "stu123",
                    "25ME012", "Mechanical", 1);
            User[] all = {admin, f1, f2, lib, ec, s1, s2, s3, s4};
            for (User u : all) {
                us.addUser(u);
            }

            AcademicService ac = sys.getAcademicService();
            ac.addCourse(new Course("CS201", "Data Structures", 4, 60, 2, f1), admin);
            ac.addCourse(new Course("CS205", "Object Oriented Programming", 4, 60, 1, f1), admin);
            ac.addCourse(new Course("CS301", "Database Management Systems", 3, 40, 3, f1), admin);
            ac.addCourse(new Course("EC210", "Digital Electronics", 3, 50, 1, f2), admin);
            ac.addCourse(new Course("MA201", "Discrete Mathematics", 3, 2, 1, f2), admin);
            ac.addCourse(new Course("HS101", "Professional Communication", 2, 80, 1, f2), admin);

            ac.registerCourse("S101", "CS201");
            ac.registerCourse("S101", "CS205");
            ac.registerCourse("S101", "MA201");
            ac.registerCourse("S102", "CS201");
            ac.registerCourse("S102", "CS205");
            ac.registerCourse("S102", "MA201");   // MA201 is now full (capacity 2)
            ac.registerCourse("S103", "CS301");
            ac.registerCourse("S103", "EC210");
            ac.registerCourse("S104", "HS101");
            ac.enterMarks("S101", "CS201", 86, f1);
            ac.enterMarks("S101", "CS205", 93, f1);
            ac.enterMarks("S101", "MA201", 71, f2);
            ac.enterMarks("S102", "CS201", 74, f1);
            ac.enterMarks("S102", "CS205", 66, f1);
            ac.enterMarks("S103", "EC210", 58, f2);

            LibraryService ls = sys.getLibraryService();
            ls.addBook(new Book("9780596009205", "Head First Java", "Kathy Sierra", "Programming", "R1-A", 650, 3), lib);
            ls.addBook(new Book("9780134685991", "Effective Java", "Joshua Bloch", "Programming", "R1-B", 899, 2), lib);
            ls.addBook(new Book("9780262033848", "Introduction to Algorithms", "Thomas H. Cormen", "Algorithms", "R2-A", 1450, 4), lib);
            ls.addBook(new Book("9780132350884", "Clean Code", "Robert C. Martin", "Software Engineering", "R3-C", 720, 1), lib);
            ls.addBook(new Book("9780073523323", "Database System Concepts", "Abraham Silberschatz", "Databases", "R2-D", 980, 3), lib);
            ls.addBook(new Book("9780132126953", "Computer Networks", "Andrew S. Tanenbaum", "Networking", "R4-A", 875, 2), lib);
            ls.addBook(new Book("9780132774208", "Digital Design", "M. Morris Mano", "Electronics", "R5-B", 690, 2), lib);
            ls.addBook(new Book("9780201616224", "The Pragmatic Programmer", "Andrew Hunt", "Software Engineering", "R3-A", 760, 2), lib);

            LocalDate today = LocalDate.now();
            ls.issueBook("9780596009205", "S101", today.minusDays(20), lib); // 6 days overdue
            ls.issueBook("9780132350884", "S102", today.minusDays(3), lib);  // only copy -> unavailable
            ls.issueBook("9780262033848", "F201", today.minusDays(40), lib); // 10 days overdue
            ls.issueBook("9780073523323", "S103", today.minusDays(5), lib);

            EventService es = sys.getEventService();
            Event hack = es.createEvent(new Event("Hackathon 2026", EventCategory.TECHNICAL, "Innovation Lab",
                    today.plusDays(2), LocalTime.of(9, 0), 50, 200), ec);
            Event fest = es.createEvent(new Event("Spring Cultural Fest", EventCategory.CULTURAL, "Open Air Theatre",
                    today.plusDays(15), LocalTime.of(17, 30), 300, 100), ec);
            Event ai = es.createEvent(new Event("Hands-on AI Workshop", EventCategory.WORKSHOP, "Seminar Hall 2",
                    today.plusDays(7), LocalTime.of(10, 0), 3, 150), ec);
            es.createEvent(new Event("Research Methods Seminar", EventCategory.SEMINAR, "Auditorium",
                    today.plusDays(10), LocalTime.of(11, 0), 100, 0), ec);
            es.createEvent(new Event("Code Sprint Competition", EventCategory.COMPETITION, "CS Lab 3",
                    today.plusDays(20), LocalTime.of(14, 0), 80, 50), ec);

            es.registerEvent("S101", hack.getEventId(), TicketCategory.EARLY_BIRD);
            es.registerEvent("S101", ai.getEventId(), TicketCategory.GENERAL);
            es.registerEvent("S102", ai.getEventId(), TicketCategory.CAMPUS_MEMBER);
            es.registerEvent("S103", ai.getEventId(), TicketCategory.GENERAL);  // AI workshop now full (3)
            es.registerEvent("S102", fest.getEventId(), TicketCategory.GENERAL);
            es.registerEvent("F201", hack.getEventId(), TicketCategory.VOLUNTEER);

            // start with a clean notification centre
            sys.getNotificationService().clearAll();
            sys.getNotificationService().sendNotification(Notifiable.ALL,
                    "Welcome to the Smart University Campus Management System!", NotificationType.SYSTEM);
        } catch (SucmsException e) {
            throw new IllegalStateException("Sample data could not be loaded: " + e.getMessage(), e);
        }
    }
}
