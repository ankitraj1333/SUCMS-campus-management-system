package com.sucms.interfaces;

import com.sucms.exceptions.SucmsException;

/**
 * Registration / cancellation of a participant for something that has limited
 * capacity. Implemented by both AcademicService (course registration) and
 * EventService (event registration), so the same interface reference can be
 * used for either.
 */
public interface Registrable {

    /**
     * Registers the participant for the target (course code / event ID).
     *
     * @return a confirmation message
     */
    String register(String participantId, String targetId) throws SucmsException;

    /** Cancels an existing registration. */
    void cancelRegistration(String participantId, String targetId) throws SucmsException;

    /** True if the participant currently holds an active registration. */
    boolean isRegistered(String participantId, String targetId);
}
