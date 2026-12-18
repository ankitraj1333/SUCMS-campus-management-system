package com.sucms.model;

/** An administrator: manages users, generates reports, monitors the whole system. */
public class Administrator extends User {

    private String office;

    public Administrator(String userId, String name, String email, String phone, String password, String office) {
        super(userId, name, email, phone, password);
        this.office = office;
    }

    @Override
    public Role getRole() {
        return Role.ADMINISTRATOR;
    }

    @Override
    public String displayProfile() {
        return super.displayProfile() + String.format("%-14s: %s%n%-14s: %s%n",
                "Office", office, "Access", "Full system access");
    }

    @Override
    public String getDashboardMessage() {
        return "Welcome, " + getName() + ". You have full administrative access to SUCMS.";
    }

    public String getOffice() { return office; }
    public void setOffice(String office) { this.office = office; }
}
