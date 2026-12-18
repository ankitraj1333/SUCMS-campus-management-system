package com.sucms.model;

/** A librarian: manages books, issues and returns them. */
public class Librarian extends User {

    private String employeeId;
    private String shift;

    public Librarian(String userId, String name, String email, String phone, String password,
                     String employeeId, String shift) {
        super(userId, name, email, phone, password);
        this.employeeId = employeeId;
        this.shift = shift;
    }

    @Override
    public Role getRole() {
        return Role.LIBRARIAN;
    }

    @Override
    public String displayProfile() {
        return super.displayProfile()
                + String.format("%-14s: %s%n%-14s: %s%n", "Employee ID", employeeId, "Shift", shift);
    }

    @Override
    public String getDashboardMessage() {
        return "Welcome, " + getName() + ". Manage books, issue/return and monitor overdue items (" + shift + " shift).";
    }

    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getShift() { return shift; }
    public void setShift(String shift) { this.shift = shift; }
}
