package com.sucms.service;

import com.sucms.exceptions.DuplicateRegistrationException;
import com.sucms.exceptions.EventFullException;
import com.sucms.exceptions.InvalidIdException;
import com.sucms.exceptions.InvalidInputException;
import com.sucms.exceptions.SucmsException;
import com.sucms.exceptions.UnauthorizedActionException;
import com.sucms.interfaces.Notifiable;
import com.sucms.interfaces.Registrable;
import com.sucms.interfaces.Searchable;
import com.sucms.model.Event;
import com.sucms.model.Faculty;
import com.sucms.model.NotificationType;
import com.sucms.model.Registration;
import com.sucms.model.Role;
import com.sucms.model.Student;
import com.sucms.model.TicketCategory;
import com.sucms.model.User;
import com.sucms.util.Validator;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Event creation and event registration. */
public class EventService implements Searchable<Event>, Registrable {

    /** Registrations cannot be cancelled when the event is this many days away or less. */
    public static final int CANCELLATION_CUTOFF_DAYS = 1;

    private final DataStore store;
    private final UserService userService;
    private final Notifiable notifier;

    public EventService(DataStore store, UserService userService, Notifiable notifier) {
        this.store = store;
        this.userService = userService;
        this.notifier = notifier;
    }

    /** Validates and creates a new event; an ID is generated automatically. */
    public Event createEvent(Event event, User performedBy) throws SucmsException {
        AccessControl.requireRole(performedBy, Role.EVENT_COORDINATOR, Role.ADMINISTRATOR);
        Validator.requireNonBlank(event.getName(), "Event name");
        Validator.requireNonBlank(event.getVenue(), "Venue");
        if (event.getCategory() == null) {
            throw new InvalidInputException("Please choose an event category.");
        }
        if (event.getDate() == null || event.getTime() == null) {
            throw new InvalidInputException("Event date and time are required.");
        }
        if (event.getDate().isBefore(LocalDate.now())) {
            throw new InvalidInputException("Event date " + event.getDate() + " is in the past.");
        }
        Validator.requireRange(event.getCapacity(), 1, 10000, "Capacity");
        Validator.requireRange(event.getFee(), 0, 100000, "Registration fee");

        synchronized (store.lock) {
            event.setEventId(store.nextEventId());
            event.setCoordinatorId(performedBy.getUserId());
            store.events.add(event);
        }
        notifier.sendNotification(Notifiable.ALL, "New event: " + event.getName() + " (" + event.getCategory()
                + ") on " + event.getDate() + " at " + event.getVenue() + ".", NotificationType.EVENT);
        return event;
    }

    @Override
    public Event findById(String eventId) throws InvalidIdException {
        if (eventId == null || eventId.isBlank()) {
            throw new InvalidIdException("Please select an event.");
        }
        synchronized (store.lock) {
            for (Event e : store.events) {
                if (e.getEventId().equalsIgnoreCase(eventId.trim())) {
                    return e;
                }
            }
        }
        throw new InvalidIdException("No event found with ID '" + eventId.trim() + "'.");
    }

    @Override
    public List<Event> search(String keyword) {
        String k = keyword == null ? "" : keyword.trim().toLowerCase();
        List<Event> result = new ArrayList<>();
        synchronized (store.lock) {
            for (Event e : store.events) {
                if (k.isEmpty() || e.getEventId().toLowerCase().contains(k) || e.getName().toLowerCase().contains(k)
                        || e.getVenue().toLowerCase().contains(k)
                        || e.getCategory().toString().toLowerCase().contains(k)) {
                    result.add(e);
                }
            }
        }
        result.sort(Comparator.comparing(Event::getDateTime));
        return result;
    }

    public List<Event> getAllEvents() {
        return search("");
    }

    public List<Event> getUpcomingEvents(LocalDate today) {
        List<Event> result = new ArrayList<>();
        for (Event e : getAllEvents()) {
            if (e.isUpcoming(today)) {
                result.add(e);
            }
        }
        return result;
    }

    /** Registers a student or faculty member for an event with the chosen ticket category. */
    public Registration registerEvent(String participantId, String eventId, TicketCategory ticket)
            throws SucmsException {
        User user = userService.findById(participantId);
        if (!(user instanceof Student) && !(user instanceof Faculty)) {
            throw new UnauthorizedActionException("Only students and faculty members can register for events.");
        }
        Event event = findById(eventId);
        if (ticket == null) {
            ticket = TicketCategory.GENERAL;
        }
        if (event.getDate().isBefore(LocalDate.now())) {
            throw new InvalidInputException("Registration closed: " + event.getName() + " has already taken place.");
        }
        Registration registration;
        synchronized (store.lock) {
            if (findActiveRegistration(participantId, event.getEventId()) != null) {
                throw new DuplicateRegistrationException(user.getName() + " is already registered for "
                        + event.getName() + ".");
            }
            if (event.isFull()) {
                throw new EventFullException(event.getName() + " is full (" + event.getCapacity()
                        + " participants). No seats available.");
            }
            registration = new Registration(store.nextRegistrationId(), user, event, ticket);
            store.registrations.add(registration);
            event.incrementRegistrations();
        }
        notifier.sendNotification(user.getUserId(), "Event registration confirmed: " + event.getName()
                + " on " + event.getDate() + " (" + registration.getRegistrationId() + ").", NotificationType.EVENT);
        return registration;
    }

    @Override
    public String register(String participantId, String targetId) throws SucmsException {
        Registration r = registerEvent(participantId, targetId, TicketCategory.GENERAL);
        return "Registered for " + r.getEventName() + " (" + r.getRegistrationId() + ").";
    }

    /** Cancellation rule: not allowed within 1 day of the event. */
    @Override
    public void cancelRegistration(String participantId, String eventId) throws SucmsException {
        Event event = findById(eventId);
        synchronized (store.lock) {
            Registration r = findActiveRegistration(participantId, event.getEventId());
            if (r == null) {
                throw new InvalidIdException(participantId + " has no active registration for " + event.getName() + ".");
            }
            if (!event.getDate().isAfter(LocalDate.now().plusDays(CANCELLATION_CUTOFF_DAYS))) {
                throw new InvalidInputException("Cancellation closed: registrations cannot be cancelled within "
                        + CANCELLATION_CUTOFF_DAYS + " day of the event (" + event.getDate() + ").");
            }
            r.cancel();
            event.decrementRegistrations();
        }
        notifier.sendNotification(participantId, "Your registration for " + event.getName() + " was cancelled.",
                NotificationType.EVENT);
    }

    @Override
    public boolean isRegistered(String participantId, String eventId) {
        synchronized (store.lock) {
            return findActiveRegistration(participantId, eventId) != null;
        }
    }

    private Registration findActiveRegistration(String participantId, String eventId) {
        for (Registration r : store.registrations) {
            if (r.isActive() && r.getParticipantId().equalsIgnoreCase(participantId)
                    && r.getEventId().equalsIgnoreCase(eventId)) {
                return r;
            }
        }
        return null;
    }

    public List<Registration> getAllRegistrations() {
        synchronized (store.lock) {
            return new ArrayList<>(store.registrations);
        }
    }

    /** Active registrations for one event. */
    public List<Registration> getRegistrationsForEvent(String eventId) {
        List<Registration> result = new ArrayList<>();
        for (Registration r : getAllRegistrations()) {
            if (r.isActive() && r.getEventId().equalsIgnoreCase(eventId)) {
                result.add(r);
            }
        }
        return result;
    }

    /** All registrations (including cancelled) of one participant. */
    public List<Registration> getRegistrationsForParticipant(String participantId) {
        List<Registration> result = new ArrayList<>();
        for (Registration r : getAllRegistrations()) {
            if (r.getParticipantId().equalsIgnoreCase(participantId)) {
                result.add(r);
            }
        }
        return result;
    }
}
