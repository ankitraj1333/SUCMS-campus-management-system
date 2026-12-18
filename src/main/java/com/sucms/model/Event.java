package com.sucms.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** A university event with limited capacity and a registration fee. */
public class Event {

    private String eventId;
    private String name;
    private EventCategory category;
    private String venue;
    private LocalDate date;
    private LocalTime time;
    private int capacity;
    private double fee;
    private String coordinatorId;
    private int registeredCount;

    public Event(String name, EventCategory category, String venue, LocalDate date, LocalTime time,
                 int capacity, double fee) {
        this.name = name;
        this.category = category;
        this.venue = venue;
        this.date = date;
        this.time = time;
        this.capacity = capacity;
        this.fee = fee;
    }

    public boolean isFull() { return registeredCount >= capacity; }
    public int getAvailableSeats() { return Math.max(0, capacity - registeredCount); }

    public double getOccupancy() {
        return capacity == 0 ? 0 : (double) registeredCount / capacity;
    }

    public boolean isUpcoming(LocalDate today) {
        return !date.isBefore(today);
    }

    public LocalDateTime getDateTime() {
        return LocalDateTime.of(date, time);
    }

    public void incrementRegistrations() { registeredCount++; }
    public void decrementRegistrations() { if (registeredCount > 0) registeredCount--; }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public EventCategory getCategory() { return category; }
    public void setCategory(EventCategory category) { this.category = category; }
    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public LocalTime getTime() { return time; }
    public void setTime(LocalTime time) { this.time = time; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public double getFee() { return fee; }
    public void setFee(double fee) { this.fee = fee; }
    public String getCoordinatorId() { return coordinatorId; }
    public void setCoordinatorId(String coordinatorId) { this.coordinatorId = coordinatorId; }
    public int getRegisteredCount() { return registeredCount; }

    @Override
    public String toString() {
        return eventId + " - " + name;
    }
}
