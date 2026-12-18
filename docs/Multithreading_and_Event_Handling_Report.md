# SUCMS – Multithreading and JavaFX Event Handling Report

## 1. Why multithreading is useful in SUCMS

A JavaFX application has one **JavaFX Application Thread**. It draws the screen and handles every click and key press.
If a slow task runs on this thread (scanning all books for overdue items, or building a large report), the window **freezes**. Buttons stop responding and the progress bar stops moving.

SUCMS moves that work to background threads:

* The **Notification-Checker** keeps watching for overdue books and upcoming events without the user having to click anything.
* The **Report-Generator** builds reports while the user keeps working in other tabs.
* The GUI stays responsive the whole time.

## 2. Thread 1 – Background notification checker

**Class:** `NotificationService.startBackgroundChecker()`
**Thread name:** `Notification-Checker` (daemon thread, started in `MainApp.start()`)

```java
Runnable task = () -> {
    while (running) {
        runChecks(library, events, LocalDate.now());
        Thread.sleep(intervalMillis);          // 15 seconds
    }
};
checkerThread = new Thread(task, "Notification-Checker");
checkerThread.setDaemon(true);
checkerThread.start();
```

Each cycle:
1. Gets the list of overdue issue records and creates an **OVERDUE** notification for the member and for librarians, including the fine so far.
2. Finds events happening in the next 3 days and creates **REMINDER** notifications for every registered participant and for the coordinator.
3. Records the keys of alerts it has already sent in a `ConcurrentHashMap` key-set, so the same alert isn't repeated every 15 seconds (test TC30).

It stops cleanly: `stopBackgroundChecker()` sets the `volatile boolean running` to false and interrupts the thread. `MainApp.stop()` calls it when the window closes.

The **"Run Overdue / Event Check Now"** button in the Notifications tab starts another short-lived thread (`Manual-Check`) to run the same check on demand.

## 3. Thread 2 – Background report generation

**Class:** `ReportsModule.generate()`
**Thread name:** `Report-Generator`, using a JavaFX `Task<String>`

```java
Task<String> task = new Task<>() {
    protected String call() throws Exception {
        for (...) { updateMessage(step); updateProgress(i, n); Thread.sleep(450); }
        return system.getReportGenerator().generate(type, user, studentId);
    }
};
progress.progressProperty().bind(task.progressProperty());
status.textProperty().bind(task.messageProperty());
generateButton.disableProperty().bind(task.runningProperty());
task.setOnSucceeded(e -> output.setText(task.getValue()));
new Thread(task, "Report-Generator").start();
```

* `updateProgress()` and `updateMessage()` are thread-safe ways to update the progress bar and status label from the worker.
* The **Generate** button is disabled while the task runs, so the user can't start it twice.
* `setOnSucceeded` / `setOnFailed` run on the JavaFX thread, so they are allowed to update the text area or show an error `Alert`.
* The `Thread.sleep()` calls simulate a long data-processing job so the progress bar is visible during the demo.

## 4. Updating JavaFX controls safely – `Platform.runLater()`

JavaFX controls must **only** be changed on the JavaFX Application Thread. The checker thread creates notifications, but the screen has to show them.
`DashboardView` registers a listener that hands the work over to the FX thread:

```java
notificationListener = n -> Platform.runLater(() -> onNotification(n));
system.getNotificationService().addListener(notificationListener);
```

`onNotification()` refreshes the notification list, increases the unread counter on the tab title (e.g. "Notifications (2)") and shows the message in the status bar.
The listener is removed when the user logs out (`DashboardView.dispose()`).

## 5. Safe access to shared data

The GUI thread, the checker thread and the report thread all read the same `ArrayList`s. `ArrayList` is not thread-safe, so SUCMS uses these techniques:

| Technique | Where | Purpose |
|---|---|---|
| `synchronized (store.lock)` | every read/write of `DataStore` lists | Only one thread uses a list at a time |
| Snapshots `new ArrayList<>(list)` | `getAllBooks()`, `getActiveIssues()`, … | Callers loop over a private copy, so there's no `ConcurrentModificationException` |
| Check-then-act inside one lock | `registerEvent`, `registerCourse`, `issueBook` | "Is there a seat?" and "take the seat" happen together, so capacity can't be exceeded |
| `volatile` fields | `running`, `lastCheck` in `NotificationService` | Changes made by one thread are visible to others |
| `CopyOnWriteArrayList` | notification listeners | Listeners can be added/removed while notifications are being sent |
| `ConcurrentHashMap.newKeySet()` | already-alerted keys | Thread-safe duplicate detection |
| `AtomicInteger` | `Notification` ID counter | Unique IDs without locking |
| Immutable `Notification` | model | Safe to share between threads |

**Proof (test TC31):** 60 threads try to register for an event with 30 seats at the same moment. Exactly 30 succeed, 30 get `EventFullException`, and the registered count is exactly 30.
Without the `synchronized` block the count could go over 30.

## 6. JavaFX event handling

Every user action is handled by an event handler, usually a lambda. Each handler only:
1. reads values from the controls,
2. calls **one service method** (the business logic is not written in the handler),
3. shows the result in a table/label or an `Alert`, catching `SucmsException`.

| Event type | Example in SUCMS | Code |
|---|---|---|
| Button `ActionEvent` | Login, Register, Issue, Return, Create Event, Generate Report | `button.setOnAction(e -> handleLogin())` |
| Default button / Enter key | Login button responds to Enter; marks field saves on Enter | `loginButton.setDefaultButton(true)`, `marksField.setOnAction(...)` |
| Menu actions | File → Refresh / Logout / Exit; Go to → tab; Help → About | `menuItem.setOnAction(...)` |
| Keyboard shortcut | Ctrl/Cmd + R refreshes all tabs | `setAccelerator(KeyCombination.keyCombination("Shortcut+R"))` |
| ComboBox selection | Role on the Users form changes the extra field labels; filters | `roleBox.setOnAction(e -> updateRoleFields())` |
| Table selection change | Selecting a book fills the edit form; selecting a course loads its students; selecting an event shows its registrations | `table.getSelectionModel().selectedItemProperty().addListener(...)` |
| Text change | Live search in every table | `searchField.textProperty().addListener(...)` |
| Tab selection | Switching tab refreshes its data and clears the unread count | `tabPane.getSelectionModel().selectedItemProperty().addListener(...)` |
| CheckBox | "Upcoming only", "Only courses I teach" | `checkBox.setOnAction(...)` |
| Task events | Report finished / failed | `task.setOnSucceeded(...)`, `task.setOnFailed(...)` |
| Timeline | Status-bar clock every second | `new Timeline(new KeyFrame(Duration.seconds(1), e -> ...))` |

Validation messages appear in JavaFX `Alert` dialogs (error, information and confirmation types). Confirmation dialogs protect destructive actions such as removing a user or a book, or cancelling a registration.
