package com.sucms.service;

import com.sucms.interfaces.Notifiable;
import com.sucms.model.Event;
import com.sucms.model.IssueRecord;
import com.sucms.model.Notification;
import com.sucms.model.NotificationType;
import com.sucms.model.Registration;
import com.sucms.model.Role;
import com.sucms.model.User;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Stores notifications and runs the background checker thread (THREAD 1).
 * <p>
 * The checker periodically looks for overdue books and events happening in the
 * next few days and creates notifications. It never touches JavaFX controls
 * directly; instead it calls registered listeners, and the GUI listener uses
 * Platform.runLater() to update the screen on the JavaFX Application Thread.
 */
public class NotificationService implements Notifiable {

    /** Events this many days away (or fewer) trigger a reminder. */
    public static final int REMINDER_DAYS = 3;

    private final DataStore store;
    private final List<Consumer<Notification>> listeners = new CopyOnWriteArrayList<>();
    /** Keys of alerts already generated, so the same alert is not repeated every cycle. */
    private final Set<String> alreadyAlerted = ConcurrentHashMap.newKeySet();

    private volatile boolean running;
    private volatile LocalDateTime lastCheck;
    private volatile int checksPerformed;
    private Thread checkerThread;

    public NotificationService(DataStore store) {
        this.store = store;
    }

    @Override
    public Notification sendNotification(String recipient, String message, NotificationType type) {
        Notification n = new Notification(recipient, message, type);
        synchronized (store.lock) {
            store.notifications.add(n);
        }
        for (Consumer<Notification> l : listeners) {
            l.accept(n);
        }
        return n;
    }

    /** Notifications addressed to the user, to their role, or to everyone; newest first. */
    @Override
    public List<Notification> getNotificationsFor(User user) {
        String role = Notifiable.roleRecipient(user.getRole());
        List<Notification> result = new ArrayList<>();
        synchronized (store.lock) {
            for (Notification n : store.notifications) {
                String r = n.getRecipient();
                if (r.equalsIgnoreCase(user.getUserId()) || r.equals(ALL) || r.equals(role)
                        || user.getRole() == Role.ADMINISTRATOR) {
                    result.add(n);
                }
            }
        }
        Collections.reverse(result);
        return result;
    }

    public boolean isVisibleTo(Notification n, User user) {
        String r = n.getRecipient();
        return r.equalsIgnoreCase(user.getUserId()) || r.equals(ALL)
                || r.equals(Notifiable.roleRecipient(user.getRole())) || user.getRole() == Role.ADMINISTRATOR;
    }

    public List<Notification> getAllNotifications() {
        synchronized (store.lock) {
            return new ArrayList<>(store.notifications);
        }
    }

    public void clearAll() {
        synchronized (store.lock) {
            store.notifications.clear();
        }
        alreadyAlerted.clear();
    }

    public void addListener(Consumer<Notification> listener) {
        listeners.add(listener);
    }

    public void removeListener(Consumer<Notification> listener) {
        listeners.remove(listener);
    }

    // ------------------------------------------------------ background thread

    /**
     * One pass of the checker: creates notifications for overdue books and
     * upcoming events. Safe to call from any thread.
     *
     * @return number of new notifications created
     */
    public int runChecks(LibraryService library, EventService events, LocalDate today) {
        int created = 0;
        for (IssueRecord r : library.getOverdueRecords(today)) {
            String key = "OD-" + r.getIssueId() + "-" + today;
            if (alreadyAlerted.add(key)) {
                long days = r.getDaysOverdue(today);
                double fine = library.calculateFine(r, today);
                sendNotification(r.getMemberId(), String.format("OVERDUE: '%s' was due on %s (%d day(s) late). Fine so far: Rs. %.2f",
                        r.getBookTitle(), r.getDueDate(), days, fine), NotificationType.OVERDUE);
                sendNotification(Notifiable.roleRecipient(Role.LIBRARIAN), String.format(
                        "Overdue: '%s' issued to %s (%s), %d day(s) late.", r.getBookTitle(), r.getMemberName(),
                        r.getMemberId(), days), NotificationType.OVERDUE);
                created += 2;
            }
        }
        for (Event e : events.getUpcomingEvents(today)) {
            long daysLeft = ChronoUnit.DAYS.between(today, e.getDate());
            if (daysLeft <= REMINDER_DAYS) {
                String key = "EV-" + e.getEventId() + "-" + today;
                if (alreadyAlerted.add(key)) {
                    String when = daysLeft == 0 ? "TODAY" : "in " + daysLeft + " day(s)";
                    for (Registration reg : events.getRegistrationsForEvent(e.getEventId())) {
                        sendNotification(reg.getParticipantId(), "Reminder: " + e.getName() + " is " + when
                                + " at " + e.getTime() + ", " + e.getVenue() + ".", NotificationType.REMINDER);
                        created++;
                    }
                    if (e.getCoordinatorId() != null) {
                        sendNotification(e.getCoordinatorId(), String.format("Upcoming: %s is %s. %d/%d seats filled.",
                                e.getName(), when, e.getRegisteredCount(), e.getCapacity()), NotificationType.REMINDER);
                        created++;
                    }
                }
            }
        }
        lastCheck = LocalDateTime.now();
        checksPerformed++;
        return created;
    }

    /** Starts the periodic background checker (daemon thread). */
    public synchronized void startBackgroundChecker(LibraryService library, EventService events, long intervalMillis) {
        if (running) {
            return;
        }
        running = true;
        Runnable task = () -> {
            while (running) {
                try {
                    runChecks(library, events, LocalDate.now());
                    Thread.sleep(intervalMillis);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (RuntimeException ex) {
                    // never let one bad cycle kill the thread
                    System.err.println("Notification checker error: " + ex.getMessage());
                }
            }
        };
        checkerThread = new Thread(task, "Notification-Checker");
        checkerThread.setDaemon(true);
        checkerThread.start();
    }

    public synchronized void stopBackgroundChecker() {
        running = false;
        if (checkerThread != null) {
            checkerThread.interrupt();
            checkerThread = null;
        }
    }

    public boolean isRunning() { return running; }
    public LocalDateTime getLastCheck() { return lastCheck; }
    public int getChecksPerformed() { return checksPerformed; }
}
