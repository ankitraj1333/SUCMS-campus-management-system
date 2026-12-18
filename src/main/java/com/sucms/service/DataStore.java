package com.sucms.service;

import com.sucms.model.AcademicRecord;
import com.sucms.model.Book;
import com.sucms.model.Course;
import com.sucms.model.Event;
import com.sucms.model.IssueRecord;
import com.sucms.model.Notification;
import com.sucms.model.Registration;
import com.sucms.model.User;
import java.util.ArrayList;

/**
 * Central in-memory storage: every collection of objects lives here.
 * <p>
 * Because the GUI thread and background threads use these lists at the same
 * time, every read or write must happen while holding {@link #lock}.
 * Services return copies ("snapshots") so callers never iterate a list that
 * another thread is modifying.
 */
public class DataStore {

    /** Single lock guarding all collections below. */
    final Object lock = new Object();

    final ArrayList<User> users = new ArrayList<>();
    final ArrayList<Course> courses = new ArrayList<>();
    final ArrayList<AcademicRecord> academicRecords = new ArrayList<>();
    final ArrayList<Book> books = new ArrayList<>();
    final ArrayList<IssueRecord> issueRecords = new ArrayList<>();
    final ArrayList<Event> events = new ArrayList<>();
    final ArrayList<Registration> registrations = new ArrayList<>();
    final ArrayList<Notification> notifications = new ArrayList<>();

    private int nextIssueNo = 1;
    private int nextEventNo = 1;
    private int nextRegistrationNo = 1;

    String nextIssueId() {
        synchronized (lock) {
            return String.format("ISS%03d", nextIssueNo++);
        }
    }

    String nextEventId() {
        synchronized (lock) {
            return String.format("EV%03d", nextEventNo++);
        }
    }

    String nextRegistrationId() {
        synchronized (lock) {
            return String.format("REG%04d", nextRegistrationNo++);
        }
    }
}
