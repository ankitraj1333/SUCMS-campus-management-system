# SUCMS – Design Document

## 1. Overview

SUCMS automates academic, library, event and notification activities of a university. Five kinds of users log in through a JavaFX interface and each gets a dashboard with the modules for their role.

The application has three layers:

| Layer | Package | Responsibility |
|---|---|---|
| Model | `com.sucms.model` | Data classes (objects) with private fields and behaviour |
| Service | `com.sucms.service` | Business rules, validation, permissions, threads, reports |
| GUI | `com.sucms.ui` | JavaFX screens; event handlers call service methods |

Supporting packages: `interfaces`, `exceptions`, `util` (validation and sample data), `tests`.

## 2. Classes (59 source files)

### 2.1 Model classes

| Class | Purpose |
|---|---|
| `User` (abstract) | Common fields `userId, name, email, phone, password`; abstract `getRole()` and `getDashboardMessage()`; overridable `displayProfile()` |
| `LibraryMember` (abstract, extends User) | Users who can borrow books; abstract `getMaxBooksAllowed()`, `getLoanPeriodDays()` |
| `Student` | Roll number, department, semester, `ArrayList<AcademicRecord>`; `calculateAverage()`, `calculateGpa()`, `displayRecord()` |
| `Faculty` | Employee ID, department, designation, courses handled |
| `Librarian`, `EventCoordinator`, `Administrator` | Role-specific details |
| `Course` | Code, name, credits, instructor, capacity, minimum semester, enrolled students |
| `AcademicRecord` | Marks of one student in one course; grade and grade point |
| `Book` | ISBN, title, author, category, rack, price, total/available copies |
| `IssueRecord` | One copy issued to a member: issue, due and return dates, fine |
| `Event` | ID, name, category, venue, date, time, capacity, fee, registered count |
| `Registration` | Participant ↔ event link, ticket category, status, timestamp (implements `Payable`) |
| `Notification` | Immutable message with recipient, type and timestamp |
| Enums | `Role`, `EventCategory`, `TicketCategory`, `RegistrationStatus`, `NotificationType` |

### 2.2 Service classes

| Class | Purpose |
|---|---|
| `DataStore` | Holds every `ArrayList` of objects and the lock that guards them |
| `UserService` | Add / search / remove users, login (`authenticate`) |
| `AcademicService` | Courses, course registration, marks entry |
| `LibraryService` | Book CRUD, search, issue, return, fines, overdue list |
| `EventService` | Create events, register / cancel, occupancy |
| `NotificationService` | Stores notifications; runs the background checker thread |
| `ReportGenerator` | Builds the five text reports |
| `AccessControl` | Role-based permission check |
| `CampusSystem` | Creates and connects all services |

### 2.3 GUI classes

`MainApp` (JavaFX `Application`), `LoginView`, `DashboardView`, the abstract `ModuleView`, and one subclass per tab: `ProfileModule`, `UsersModule`, `AcademicsModule`, `LibraryModule`, `EventsModule`, `NotificationsModule`, `ReportsModule`. `UiUtil` holds shared helpers for dialogs and tables.

## 3. Encapsulation

* All important fields are `private`. Example: `Book.availableCopies` can only change through `issueCopy()` and `returnCopy()`, so the count can never become negative.
* `User.password` has **no getter**. It can only be verified with `checkPassword()` or changed with `changePassword()`.
* `Student.getAcademicRecords()` returns an unmodifiable list, so other classes cannot add records behind the student's back.
* `Student.setSemester()` rejects values outside 1–8.

## 4. Constructors

* Every model class sets its state through a parameterized constructor, e.g. `new Student(id, name, email, phone, password, roll, dept, semester)`.
* `Book` has a **default constructor** that creates a placeholder book, plus a parameterized one.
* `Course` has **two overloaded constructors**: with and without an instructor. The second calls the first with `this(...)`.
* Subclass constructors call `super(...)`, e.g. `Student` → `LibraryMember` → `User`.

## 5. Inheritance hierarchy

```
User (abstract)
├── LibraryMember (abstract)
│   ├── Student
│   └── Faculty
├── Librarian
├── EventCoordinator
└── Administrator

SucmsException (extends Exception)
├── InvalidIdException            ├── CourseFullException
├── DuplicateIdException          ├── DuplicateRegistrationException
├── BookUnavailableException      ├── InvalidInputException
├── EventFullException            └── UnauthorizedActionException

ModuleView (abstract, GUI)
└── ProfileModule, UsersModule, AcademicsModule, LibraryModule,
    EventsModule, NotificationsModule, ReportsModule
```

## 6. Abstract classes

| Abstract class | Abstract methods | Why abstract |
|---|---|---|
| `User` | `getRole()`, `getDashboardMessage()` | A user must be a concrete kind of user. You can't create a plain `User`. |
| `LibraryMember` | `getMaxBooksAllowed()`, `getLoanPeriodDays()` | Students (3 books / 14 days) and faculty (5 books / 30 days) have different limits. |
| `ModuleView` | `getTitle()`, `build()`, `refresh()` | Every dashboard tab has the same life-cycle but different content. |

## 7. Polymorphism

**Runtime polymorphism (overriding).** All users are stored in one `ArrayList<User>` inside `DataStore`. The code below appears in `ReportGenerator.userSummaryReport()`, the Users tab and test TC08:

```java
for (User u : users.getAllUsers()) {     // static type: User
    sb.append(u.displayProfile());       // runs Student/Faculty/... version
}
```

`displayProfile()` is overridden in **all five subclasses** and in `LibraryMember`, and each override extends `super.displayProfile()`. `getDashboardMessage()` is overridden in all five subclasses and shown in the dashboard header.

`LibraryService.issueBook()` works with a `LibraryMember` reference and calls `getLoanPeriodDays()`, so the due date depends on the actual object (Student or Faculty).

**Overloading.** `LibraryService.issueBook(isbn, memberId, user)` and `issueBook(isbn, memberId, date, user)`, and similarly `returnBook(...)`.

## 8. Interfaces (4)

| Interface | Implemented by | Used through an interface reference |
|---|---|---|
| `Searchable<T>` (`findById`, `search`) | `UserService`, `AcademicService`, `LibraryService`, `EventService` | `Searchable<Book> books = libraryService;` (TC29) |
| `Registrable` (`register`, `cancelRegistration`, `isRegistered`) | `AcademicService`, `EventService` | `Registrable r = academicService; r.register("S104","EC210");` |
| `Notifiable` (`sendNotification`, `getNotificationsFor`) | `NotificationService` | Academic, library and event services only know a `Notifiable`, not the concrete class |
| `Payable` (`calculateAmount`, `getPaymentSummary`) | `Registration` | Event report adds up revenue through `Payable` |

`AcademicService` and `EventService` each implement **two interfaces**.

## 9. Collections (ArrayList of objects)

`DataStore` contains:
`ArrayList<User> users`, `ArrayList<Course> courses`, `ArrayList<AcademicRecord> academicRecords`, `ArrayList<Book> books`, `ArrayList<IssueRecord> issueRecords`, `ArrayList<Event> events`, `ArrayList<Registration> registrations`, `ArrayList<Notification> notifications`.

`Student` has its own `ArrayList<AcademicRecord>`, and `Faculty` and `Course` keep `ArrayList<String>` lists. `SampleData` also uses a `User[]` array holding different subclasses, which are added in one loop.

## 10. Exception handling

* All custom exceptions extend the checked exception `SucmsException`. Service methods declare them with `throws`, and the GUI catches `SucmsException` and shows a friendly `Alert`. The application never crashes because of bad input.

| Situation | Exception | Thrown in |
|---|---|---|
| Unknown user / book / course / event ID | `InvalidIdException` | `findById()` in each service |
| Duplicate user ID, roll number, ISBN, course code | `DuplicateIdException` | `addUser`, `addBook`, `addCourse` |
| No copies left | `BookUnavailableException` | `Book.issueCopy()` |
| Event full / course full | `EventFullException` / `CourseFullException` | `registerEvent`, `registerCourse` |
| Registering twice | `DuplicateRegistrationException` | course and event registration |
| Marks outside 0–100, bad credits/fee/capacity, past date, bad time format | `InvalidInputException` | `AcademicRecord.setMarks`, `Validator`, services |
| Wrong role or wrong password | `UnauthorizedActionException` | `AccessControl.requireRole`, `authenticate` |

* `try/catch` is used in every GUI handler; `throw` and `throws` are used in the services.
* `NumberFormatException` and `DateTimeParseException` are caught inside `Validator` and converted to `InvalidInputException`.
* The background thread catches `InterruptedException` (to stop cleanly) and `RuntimeException` (so one bad cycle doesn't kill the thread).

## 11. Main business rules

* Login needs a matching ID, password and role.
* Course registration: free seat, student's semester ≥ course minimum semester, total ≤ 24 credits, no duplicates. A course can't be dropped after marks are awarded.
* Faculty can only enter marks for courses they teach.
* Library: students may borrow up to 3 books for 14 days, faculty up to 5 books for 30 days. A member can't hold two copies of the same title. The fine is **Rs. 5 per day** after the due date. A book can't be removed while copies are issued.
* Events: the date can't be in the past and capacity/fee must be valid. Registrations can't exceed capacity and can't be cancelled within 1 day of the event. The ticket category sets the price (General 100%, Early Bird 80%, Club Member 50%, Volunteer free).

## 12. Optional extensions included

* Role-based authentication with password and change-password screen
* Search and filter in every table
* Export of reports to `.txt`
* Highlighted overdue rows and colour-coded notifications
* Live status bar (background checker status and clock)
