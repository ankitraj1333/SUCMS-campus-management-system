# SUCMS – Faculty Demonstration Guide (about 15 minutes)

Follow this script during your demo or viva. Each step names the OOP concept you are showing, so you can say it out loud.

**Before you start:** open the project in NetBeans, press **Run (F6)** once to check it starts, then close it and run it again fresh for the faculty.
All the data below is loaded automatically every time the app starts.

---

## Part A – Show the code structure (2 min)

Open the **Projects** panel in NetBeans and expand the packages:

| Say this | Point at |
|---|---|
| "Model, service and GUI are separated." | packages `model`, `service`, `ui` |
| "`User` is an **abstract class** with two abstract methods." | `model/User.java`: `getRole()`, `getDashboardMessage()` |
| "This is our **inheritance hierarchy**: User → LibraryMember → Student / Faculty, plus Librarian, EventCoordinator, Administrator." | `model/` folder |
| "Fields are **private**; the password has no getter (**encapsulation**)." | `User.java` fields and `checkPassword()` |
| "We have **four interfaces**." | `interfaces/` folder; `EventService implements Searchable<Event>, Registrable` |
| "We have our **own exception hierarchy**." | `exceptions/` folder |
| "All collections are **ArrayLists of objects**, protected by one lock." | `service/DataStore.java` |

## Part B – Login and role dashboards (2 min)

1. Click **Login** with an empty ID → alert *"User ID is required."* (**exception handling**)
2. Select **Student**, type `S101` and a wrong password → *"Incorrect password"* alert.
3. Select role **Librarian** but type `S101 / stu123` → *"S101 is not registered as Librarian"*.
4. Log in correctly as **Student S101 / stu123**.
   * Point at the header message, which comes from `getDashboardMessage()` overridden in `Student` (**polymorphism**).
   * The student sees only 6 tabs. Log out later and show that the admin sees more (**role-based dashboard**).

## Part C – Student features (3 min) – logged in as S101

1. **My Profile**: "This text comes from `displayProfile()` called on a `User` reference; the `Student` version runs."
2. **Academics**:
   * Select **MA201** → *Register* → alert **Duplicate Registration**.
   * Point at *My Academic Record*: marks, grades, **weighted average 84.45 %** and GPA (`calculateAverage()`).
3. **Library**: type `java` in the search box (search by title/author/ISBN). Show *My Borrowed Books*: Head First Java is **OVERDUE** (red) with a Rs. 30 fine.
4. **Events**:
   * Choose ticket **Club Member (50% off)**, select **Code Sprint Competition** → *Register* → a confirmation dialog shows the amount (**Payable interface**).
   * Select **Spring Cultural Fest** → Register → then in *My Registrations* cancel it (allowed because it's more than a day away).
5. **Notifications**: the overdue and reminder messages were created by the **background thread**.
6. Logout (File → Logout or the Logout button).

## Part D – Exceptions on purpose (2 min)

Log in as **S104 / stu123** (semester 1):

| Action | Expected alert | Exception |
|---|---|---|
| Events → select **Hands-on AI Workshop** (3/3) → Register | Event Full | `EventFullException` |
| Academics → select **MA201** (2/2) → Register | Course Full | `CourseFullException` |
| Academics → select **CS301** (min. semester 3) → Register | "Not eligible" | `InvalidInputException` |

## Part E – Librarian (2 min) – L301 / lib123

1. Select **Clean Code** (0 / 1 available), choose member **Aarav Patel (S101)** → *Issue* → **Book Unavailable** alert.
2. Select **Effective Java**, member **Isha Reddy (S104)** → *Issue* → confirmation with due date (+14 days for a student).
3. Show filter **Overdue** in the Issue/Return table (red rows).
4. Select **ISS001** → *Return Selected Book* → alert: *"Overdue by 6 days. Fine to collect: Rs. 30.00"*.
5. Click *Clear*, fill title, author, price `500`, copies `2` and ISBN `123` → *Add* → *"ISBN must contain 10 or 13 digits"* (validation).

## Part F – Faculty (1 min) – F201 / fac123

1. Academics → tick **Only courses I teach** → select **CS205** → select **Diya Verma** → type `150` → *Save Marks* → **Invalid Input** alert.
2. Type `78` → Save → the grade updates immediately.
3. Untick *Only courses I teach*, select **EC210** (taught by Prof. Desai), pick a student, save marks → **Unauthorized Action** alert.

## Part G – Event Coordinator (1 min) – E401 / evt123

1. Events → select **Hands-on AI Workshop** → the registrations table and occupancy bar show 3 of 3 (100 %).
2. Create an event with time `7pm` → *"Time must be in 24-hour HH:mm format"*.
3. Create it properly (pick a future date, time `16:00`, capacity `40`, fee `100`) → it appears with a new ID.

## Part H – Admin, reports and multithreading (3 min) – A001 / admin123

1. **Users** tab: click different rows. "The details box calls `displayProfile()` on a `User` reference. Each row is a different subclass, so different details are printed. That's **runtime polymorphism**."
2. Create a new student (role Student, ID `S105`, valid email, 10-digit phone, roll no., department, semester).
   Then try the same ID again → **Duplicate ID** alert.
3. **Reports** tab → choose *User / Category Summary* → **Generate**.
   **While the progress bar is moving, click other tabs.** "The report runs on a separate thread (`Report-Generator`, a JavaFX `Task`), so the GUI doesn't freeze."
4. Point at the **status bar** at the bottom: "Background checker: RUNNING | last check …". This is **Thread 1**, which runs every 15 seconds.
5. Notifications → **Run Overdue / Event Check Now** (runs in another thread, then updates the screen with `Platform.runLater`).

## Part I – Automated tests (1 min)

In NetBeans: right-click `tests/SystemTests.java` → **Run File**. The output window shows **33 passed, 0 failed**.
Point at **TC31**: 60 threads compete for 30 seats and exactly 30 succeed. "That proves our synchronization works."

---

## Likely viva questions – short answers

**Q: Where is runtime polymorphism?**
`ArrayList<User>` holds Student, Faculty, Librarian, … objects. `u.displayProfile()` and `u.getDashboardMessage()` run the subclass version (Users tab, Profile tab, User Summary report).

**Q: Difference between your abstract class and interface?**
`User` shares **state** (fields like name and email) and **code** (`displayProfile`) among subclasses. A class can extend only one class.
An interface such as `Searchable` is a **contract** (`findById`, `search`) implemented by unrelated classes. A class can implement several interfaces, e.g. `EventService implements Searchable<Event>, Registrable`.

**Q: Why is `LibraryMember` abstract?**
Only students and faculty can borrow books, and they have different limits (3 books / 14 days vs 5 / 30). The abstract methods force each subclass to define its own limits.

**Q: Why custom exceptions? Checked or unchecked?**
They're checked (they extend `SucmsException extends Exception`), so the compiler forces the GUI to handle them. Their names describe the business problem (`EventFullException`), and the GUI shows the message in an Alert instead of crashing.

**Q: What is `Platform.runLater()` and why do you need it?**
JavaFX controls can only be modified on the JavaFX Application Thread. The background checker runs on another thread, so it uses `Platform.runLater()` to ask the FX thread to update the notification list.

**Q: How do you avoid two students getting the last seat?**
The capacity check and the seat booking happen inside one `synchronized (store.lock)` block in `EventService.registerEvent()`. Test TC31 proves it.

**Q: Where is encapsulation?**
All fields are private. `Book.availableCopies` changes only through `issueCopy()`/`returnCopy()`. The password can only be checked, never read. `getAcademicRecords()` returns an unmodifiable list.

**Q: Where are constructors overloaded / chained?**
`Book()` and `Book(...)`, two `Course` constructors (`this(...)`), and `super(...)` calls from `Student` → `LibraryMember` → `User`.

**Q: Why isn't the logic inside the event handlers?**
Handlers only read input and call a service method. This keeps the rules testable without a GUI (that's how `SystemTests` works) and reusable from several screens.

**Q: How is the fine calculated?**
`days overdue × Rs. 5` (`LibraryService.FINE_PER_DAY`). Days overdue = days between the due date and the return date (or today).

**Q: How is the weighted average calculated?**
Σ(marks × credits) ÷ Σ(credits) over graded courses only (`Student.calculateAverage()`).
