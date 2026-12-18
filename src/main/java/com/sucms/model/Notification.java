package com.sucms.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

/** A single notification message. Immutable, so it is safe to share between threads. */
public class Notification {

    private static final AtomicInteger COUNTER = new AtomicInteger(1);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MMM HH:mm:ss");

    private final int id;
    private final String recipient;
    private final String message;
    private final NotificationType type;
    private final LocalDateTime timestamp;

    public Notification(String recipient, String message, NotificationType type) {
        this.id = COUNTER.getAndIncrement();
        this.recipient = recipient;
        this.message = message;
        this.type = type;
        this.timestamp = LocalDateTime.now();
    }

    public int getId() { return id; }
    public String getRecipient() { return recipient; }
    public String getMessage() { return message; }
    public NotificationType getType() { return type; }
    public LocalDateTime getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return "[" + timestamp.format(FMT) + "] [" + type + "] " + message;
    }
}
