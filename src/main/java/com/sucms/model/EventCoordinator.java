package com.sucms.model;

/** An event coordinator: creates events and monitors registrations. */
public class EventCoordinator extends User {

    private String department;
    private String clubName;

    public EventCoordinator(String userId, String name, String email, String phone, String password,
                            String department, String clubName) {
        super(userId, name, email, phone, password);
        this.department = department;
        this.clubName = clubName;
    }

    @Override
    public Role getRole() {
        return Role.EVENT_COORDINATOR;
    }

    @Override
    public String displayProfile() {
        return super.displayProfile()
                + String.format("%-14s: %s%n%-14s: %s%n", "Department", department, "Club", clubName);
    }

    @Override
    public String getDashboardMessage() {
        return "Welcome, " + getName() + " (" + clubName + "). Create events and track registrations.";
    }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getClubName() { return clubName; }
    public void setClubName(String clubName) { this.clubName = clubName; }
}
