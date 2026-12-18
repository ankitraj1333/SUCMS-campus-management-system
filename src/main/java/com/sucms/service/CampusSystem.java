package com.sucms.service;

import com.sucms.util.SampleData;

/**
 * Creates and wires all services together (one object per running application).
 * The GUI uses {@link #getInstance()}; tests create their own fresh instance.
 */
public class CampusSystem {

    private static CampusSystem instance;

    private final DataStore store = new DataStore();
    private final NotificationService notificationService = new NotificationService(store);
    private final UserService userService = new UserService(store);
    private final AcademicService academicService = new AcademicService(store, userService, notificationService);
    private final LibraryService libraryService = new LibraryService(store, userService, notificationService);
    private final EventService eventService = new EventService(store, userService, notificationService);
    private final ReportGenerator reportGenerator = new ReportGenerator(userService, academicService,
            libraryService, eventService, notificationService);

    /** Application-wide instance, pre-loaded with demonstration data. */
    public static synchronized CampusSystem getInstance() {
        if (instance == null) {
            instance = new CampusSystem();
            SampleData.load(instance);
        }
        return instance;
    }

    public NotificationService getNotificationService() { return notificationService; }
    public UserService getUserService() { return userService; }
    public AcademicService getAcademicService() { return academicService; }
    public LibraryService getLibraryService() { return libraryService; }
    public EventService getEventService() { return eventService; }
    public ReportGenerator getReportGenerator() { return reportGenerator; }
}
