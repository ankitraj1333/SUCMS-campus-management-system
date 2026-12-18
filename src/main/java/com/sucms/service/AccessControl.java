package com.sucms.service;

import com.sucms.exceptions.UnauthorizedActionException;
import com.sucms.model.Role;
import com.sucms.model.User;
import java.util.Arrays;

/** Role-based permission checks. */
public final class AccessControl {

    private AccessControl() {
    }

    /**
     * @throws UnauthorizedActionException if the user's role is not one of the allowed roles
     */
    public static void requireRole(User user, Role... allowed) throws UnauthorizedActionException {
        if (user == null) {
            throw new UnauthorizedActionException("You must be logged in to perform this operation.");
        }
        for (Role r : allowed) {
            if (user.getRole() == r) {
                return;
            }
        }
        throw new UnauthorizedActionException("Access denied: a " + user.getRole()
                + " cannot perform this operation. Allowed: " + Arrays.toString(allowed));
    }
}
