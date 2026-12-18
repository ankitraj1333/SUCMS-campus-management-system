package com.sucms.service;

import com.sucms.model.Role;
import java.util.EnumSet;
import java.util.Set;

/** Available reports and which roles may generate them. */
public enum ReportType {
    STUDENT_ACADEMIC("Student Academic Report",
            EnumSet.of(Role.STUDENT, Role.FACULTY, Role.ADMINISTRATOR)),
    LIBRARY_BOOKS("Available / Issued / Overdue Book Report",
            EnumSet.of(Role.LIBRARIAN, Role.ADMINISTRATOR)),
    EVENT_OCCUPANCY("Event Registration & Occupancy Report",
            EnumSet.of(Role.EVENT_COORDINATOR, Role.ADMINISTRATOR, Role.FACULTY)),
    USER_SUMMARY("User / Category Summary Report",
            EnumSet.of(Role.ADMINISTRATOR)),
    NOTIFICATION_SUMMARY("Notification / Status Summary",
            EnumSet.allOf(Role.class));

    private final String title;
    private final Set<Role> allowedRoles;

    ReportType(String title, Set<Role> allowedRoles) {
        this.title = title;
        this.allowedRoles = allowedRoles;
    }

    public boolean isAllowedFor(Role role) {
        return allowedRoles.contains(role);
    }

    public Role[] getAllowedRoles() {
        return allowedRoles.toArray(new Role[0]);
    }

    @Override
    public String toString() {
        return title;
    }
}
