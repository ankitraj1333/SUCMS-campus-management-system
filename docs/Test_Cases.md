# SUCMS – Test Cases

All 33 cases are automated in `src/main/java/com/sucms/tests/SystemTests.java`. Run them in NetBeans with right-click → **Run File**.
Every test starts from a fresh copy of the sample data.

**Last run: 33 passed, 0 failed.**

Type: **N** = normal case, **E** = exceptional case (error must be handled gracefully).

| ID | Module | Type | Input / action | Expected result |
|---|---|---|---|---|
| TC01 | Login | N | A001 / admin123 / Administrator | Logged in as an `Administrator` object |
| TC02 | Login | E | S101 with wrong password | `UnauthorizedActionException` "Incorrect password" |
| TC03 | Login | E | S101 / stu123 but role Librarian | `UnauthorizedActionException` "not registered as Librarian" |
| TC04 | Login | E | Unknown ID X999 | `InvalidIdException` |
| TC05 | Users | N | Add student S200 "Neha Joshi", then search "neha" | Student found by ID and by name |
| TC06 | Users | E | Add another user with ID S101 | `DuplicateIdException` |
| TC07 | Users | E | Email "bad-email"; phone "12345" | `InvalidInputException` for both |
| TC08 | Polymorphism | N | Call `displayProfile()` on every element of `ArrayList<User>` | Students show roll number, faculty show designation |
| TC09 | Users | E | Admin removes own account; student removes a user | `UnauthorizedActionException` for both |
| TC10 | Academics | N | S104 registers for EC210 | Registered, notification created |
| TC11 | Academics | E | S103 registers for MA201 (capacity 2, full) | `CourseFullException` |
| TC12 | Academics | E | S101 registers for CS201 again | `DuplicateRegistrationException` |
| TC13 | Academics | E | Semester-1 student S104 registers for CS301 (min. semester 3) | `InvalidInputException` "Not eligible" |
| TC14 | Academics | N | Weighted average of S101 (86×4 + 93×4 + 71×3) / 11 | 84.45 %, 11 credits |
| TC15 | Academics | E | Enter marks 120 | `InvalidInputException` "between 0 and 100" |
| TC16 | Academics | E | F202 enters marks for CS201 (taught by F201) | `UnauthorizedActionException` |
| TC17 | Library | N | Search "bloch", "java", "978-0132350884" | 1, 2 and 1 results |
| TC18 | Library | N | Issue Effective Java to S104 | Available copies decrease by 1 |
| TC19 | Library | E | Issue Clean Code (only copy already issued) | `BookUnavailableException` |
| TC20 | Library | E | Issue a book to librarian L301 | `InvalidIdException` "not a library member" |
| TC21 | Library | N | Return Head First Java issued 20 days ago (due after 14) | Fine = 6 days × Rs. 5 = Rs. 30 |
| TC22 | Library | E | Student tries to add a book | `UnauthorizedActionException` |
| TC23 | Events | N | Coordinator creates "Robotics Expo" | Event created with generated ID EVxxx |
| TC24 | Events | E | Event dated yesterday; capacity -5 | `InvalidInputException` for both |
| TC25 | Events | E | S104 registers for the full AI Workshop (3/3) | `EventFullException` |
| TC26 | Events | E | S101 registers for Hackathon again | `DuplicateRegistrationException` |
| TC27 | Events | N + E | Cancel Cultural Fest (15 days away); cancel an event tomorrow | First succeeds (count −1); second gives `InvalidInputException` |
| TC28 | Interfaces | N | `Payable` amount of an Early Bird ticket for a Rs. 200 event | Rs. 160 |
| TC29 | Interfaces | N | Register via `Registrable` references to both services; search via `Searchable<Book>` | Works through interface references |
| TC30 | Multithreading | N | Run the overdue/event check twice on the same day | First run creates alerts; second creates 0 (no duplicates) |
| TC31 | Multithreading | N | 60 threads register at the same time for an event with 30 seats | Exactly 30 succeed, count = 30 (synchronization works) |
| TC32 | Reports | N + E | Admin generates User Summary; student tries the same | Admin gets report; student gets `UnauthorizedActionException` |
| TC33 | Validation | E | Time "25:99", capacity "abc", time "9:30" | First two rejected; "9:30" parsed as 09:30 |

## Manual GUI test checklist

Use these when you demonstrate the app. Each one is also part of the demo guide.

| # | Steps | Expected |
|---|---|---|
| G1 | Login with an empty user ID | Alert: "User ID is required." |
| G2 | Student S101 → Academics → select MA201 → Register | Alert "Duplicate Registration" |
| G3 | Student S104 → Events → select Hands-on AI Workshop → Register | Alert "Event Full" |
| G4 | Librarian → Library → select Clean Code → choose member → Issue | Alert "Book Unavailable" |
| G5 | Librarian → Return ISS001 | Alert showing Rs. 30 fine |
| G6 | Faculty F201 → Academics → CS205 → select student → marks 150 → Save | Alert "Invalid Input" |
| G7 | Coordinator → Create event with time "7pm" | Alert "Time must be in 24-hour HH:mm format" |
| G8 | Admin → Reports → Generate, then switch tabs while the progress bar moves | GUI stays responsive |
| G9 | Wait 15 seconds on any dashboard | Notification tab shows a new count when the background thread finds alerts |
