package com.sucms.interfaces;

import com.sucms.model.Notification;
import com.sucms.model.NotificationType;
import com.sucms.model.User;
import java.util.List;

/**
 * Operations for generating and reading notifications.
 * Recipient can be a user ID, "ALL", or "ROLE:&lt;ROLE_NAME&gt;".
 */
public interface Notifiable {

    String ALL = "ALL";

    static String roleRecipient(com.sucms.model.Role role) {
        return "ROLE:" + role.name();
    }

    /** Creates and stores a notification and informs any listeners (e.g. the GUI). */
    Notification sendNotification(String recipient, String message, NotificationType type);

    /** All notifications visible to the given user, newest first. */
    List<Notification> getNotificationsFor(User user);
}
