package com.sucms.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A faculty member: teaches courses, enters marks, borrows books, attends events. */
public class Faculty extends LibraryMember {

    private String employeeId;
    private String department;
    private String designation;
    private final ArrayList<String> coursesHandled = new ArrayList<>();

    public Faculty(String userId, String name, String email, String phone, String password,
                   String employeeId, String department, String designation) {
        super(userId, name, email, phone, password);
        this.employeeId = employeeId;
        this.department = department;
        this.designation = designation;
    }

    @Override
    public Role getRole() {
        return Role.FACULTY;
    }

    @Override
    public int getMaxBooksAllowed() {
        return 5;
    }

    @Override
    public int getLoanPeriodDays() {
        return 30;
    }

    public void addCourseHandled(String courseCode) {
        if (!coursesHandled.contains(courseCode)) {
            coursesHandled.add(courseCode);
        }
    }

    public List<String> getCoursesHandled() {
        return Collections.unmodifiableList(coursesHandled);
    }

    public boolean handlesCourse(String courseCode) {
        return coursesHandled.stream().anyMatch(c -> c.equalsIgnoreCase(courseCode));
    }

    @Override
    public String displayProfile() {
        return super.displayProfile()
                + String.format("%-14s: %s%n%-14s: %s%n%-14s: %s%n%-14s: %s%n",
                "Employee ID", employeeId, "Department", department, "Designation", designation,
                "Courses", coursesHandled.isEmpty() ? "None" : String.join(", ", coursesHandled));
    }

    @Override
    public String getDashboardMessage() {
        return String.format("Welcome, %s (%s, %s). You handle %d course(s).",
                getName(), designation, department, coursesHandled.size());
    }

    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }
}
