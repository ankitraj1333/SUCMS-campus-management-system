package com.sucms.model;

import com.sucms.interfaces.Payable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Links a participant (student/faculty) to an event. Implements Payable for the fee. */
public class Registration implements Payable {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm");

    private final String registrationId;
    private final User participant;
    private final Event event;
    private final TicketCategory ticketCategory;
    private final LocalDateTime timestamp;
    private RegistrationStatus status;

    public Registration(String registrationId, User participant, Event event, TicketCategory ticketCategory) {
        this.registrationId = registrationId;
        this.participant = participant;
        this.event = event;
        this.ticketCategory = ticketCategory;
        this.timestamp = LocalDateTime.now();
        this.status = RegistrationStatus.CONFIRMED;
    }

    @Override
    public double calculateAmount() {
        return event.getFee() * ticketCategory.getFeeMultiplier();
    }

    @Override
    public String getPaymentSummary() {
        return String.format("Base fee Rs. %.2f  x  %s  =  Rs. %.2f",
                event.getFee(), ticketCategory, calculateAmount());
    }

    /** Text shown in the confirmation dialog. */
    public String getConfirmationText() {
        return "Registration ID : " + registrationId + "\n"
                + "Participant     : " + participant.getName() + " (" + participant.getUserId() + ")\n"
                + "Event           : " + event.getName() + "\n"
                + "Venue           : " + event.getVenue() + "\n"
                + "Date & Time     : " + event.getDate() + " " + event.getTime() + "\n"
                + "Ticket          : " + ticketCategory + "\n"
                + "Amount          : " + getPaymentSummary() + "\n"
                + "Registered at   : " + timestamp.format(FMT);
    }

    public boolean isActive() { return status == RegistrationStatus.CONFIRMED; }
    public void cancel() { status = RegistrationStatus.CANCELLED; }

    public String getRegistrationId() { return registrationId; }
    public User getParticipant() { return participant; }
    public String getParticipantId() { return participant.getUserId(); }
    public String getParticipantName() { return participant.getName(); }
    public Event getEvent() { return event; }
    public String getEventId() { return event.getEventId(); }
    public String getEventName() { return event.getName(); }
    public TicketCategory getTicketCategory() { return ticketCategory; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getTimestampText() { return timestamp.format(FMT); }
    public RegistrationStatus getStatus() { return status; }
}
