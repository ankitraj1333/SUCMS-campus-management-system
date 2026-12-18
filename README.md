# SUCMS – Smart University Campus Management System

A Java OOP + JavaFX desktop application for managing students, courses, library books, events and notifications for a university.
It covers every concept the project statement requires: classes and objects, encapsulation, constructors, inheritance, polymorphism, ArrayLists, abstract classes, interfaces, exception handling, JavaFX event handling and multithreading.

---

## 1. Requirements

| Item | Version |
|---|---|
| JDK | 25 or newer (tested with JDK 27) |
| JavaFX | 25.0.5 (downloaded automatically by Maven) |
| IDE | Apache NetBeans (any recent version) |
| Build tool | Maven (bundled inside NetBeans, nothing to install) |

You don't need to install any JavaFX SDK. Maven downloads JavaFX the first time you build, so the first build needs internet.

## 2. Open and run in NetBeans

1. **File → Open Project…** and select the `SUCMS` folder. It shows up with a Maven icon.
2. Wait for NetBeans to finish "Priming build" / downloading dependencies (first time only).
3. Right-click the project → **Run** (or press **F6**). The login window opens.
   NetBeans runs `mvn clean javafx:run`, as configured in `nbactions.xml`.
4. To run the automated test cases: right-click `src/main/java/com/sucms/tests/SystemTests.java` → **Run File**,
   or right-click the project → **Run Maven → Run SUCMS Test Cases**.

If NetBeans asks which JDK to use, choose JDK 25 or newer: **Project Properties → Build → Compile → Java Platform**.

### Command line (optional)

```bash
mvn clean javafx:run
```

```bash
mvn compile exec:java
```

The first command starts the app; the second runs the 33 test cases.

## 3. Demo accounts

| Role | User ID | Password |
|---|---|---|
| Administrator | A001 | admin123 |
| Student | S101 (also S102, S103, S104) | stu123 |
| Faculty | F201 (also F202) | fac123 |
| Librarian | L301 | lib123 |
| Event Coordinator | E401 | evt123 |

On the login screen, pick a role and click **"Fill demo account for selected role"** to fill in the ID and password.

## 4. Project structure

```
SUCMS/
├── pom.xml                       Maven build (JavaFX dependency + run configuration)
├── nbactions.xml                 Makes NetBeans' Run button start the JavaFX app
├── README.md
├── docs/                         Design document, UML, test cases, reports, screenshots
└── src/main/
    ├── java/com/sucms/
    │   ├── Launcher.java          plain main() that starts the app
    │   ├── model/                 entity classes (User hierarchy, Book, Course, Event, …)
    │   ├── interfaces/            Searchable, Registrable, Notifiable, Payable
    │   ├── exceptions/            SucmsException + 8 custom exceptions
    │   ├── service/               business logic, DataStore, threads, reports
    │   ├── util/                  Validator, SampleData
    │   ├── ui/                    JavaFX screens (Login, Dashboard, one class per module)
    │   └── tests/                 SystemTests – 33 automated test cases
    └── resources/com/sucms/styles.css
```

Model classes, business logic (services) and GUI classes are kept separate. Event handlers in `ui/` only read input, call a service method and show the result. All rules live in `service/`.

## 5. Modules (JavaFX tabs)

| Tab | Who sees it | Main features |
|---|---|---|
| My Profile | everyone | polymorphic `displayProfile()`, change password |
| Users | Admin | create any type of user, search, view, remove |
| Academics | Student, Faculty, Admin | course catalogue, register/drop, marks entry, weighted average & GPA |
| Library | Student, Faculty, Librarian, Admin | add/update/remove books, search, issue/return, overdue list, fines |
| Events | Student, Faculty, Coordinator, Admin | create events, ticket categories, register/cancel, occupancy |
| Notifications | everyone | live notification centre fed by a background thread |
| Reports | everyone (role-filtered) | 5 reports generated on a background thread, save as .txt |

## 6. Documentation in `docs/`

| File | Contents |
|---|---|
| `Design_Document.md` | classes, abstract classes, interfaces, polymorphism, exceptions |
| `UML_Class_Diagram.html` | class diagram (open in a browser) |
| `Test_Cases.md` | 33 test cases, normal and exceptional |
| `Multithreading_and_Event_Handling_Report.md` | why and how threads and event handlers are used |
| `FACULTY_DEMO_GUIDE.md` | step-by-step script for the viva / demonstration |
| `screenshots/` | PNG screenshots of the main screens |

---

## Team

Built as the Object-Oriented Programming course project at Shiv Nadar University by **Ankit Raj**, **Akshat Negi** and **Jagrit Jain**.
