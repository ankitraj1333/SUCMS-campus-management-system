package com.sucms.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A course offered by the university. */
public class Course {

    private final String courseCode;
    private String courseName;
    private int credits;
    private String instructorId;
    private String instructorName;
    private int capacity;
    private int minSemester;
    private final ArrayList<String> enrolledStudentIds = new ArrayList<>();

    public Course(String courseCode, String courseName, int credits, int capacity, int minSemester) {
        this.courseCode = courseCode;
        this.courseName = courseName;
        this.credits = credits;
        this.capacity = capacity;
        this.minSemester = minSemester;
        this.instructorId = "";
        this.instructorName = "Not assigned";
    }

    public Course(String courseCode, String courseName, int credits, int capacity, int minSemester, Faculty instructor) {
        this(courseCode, courseName, credits, capacity, minSemester);
        assignInstructor(instructor);
    }

    public final void assignInstructor(Faculty faculty) {
        if (faculty != null) {
            this.instructorId = faculty.getUserId();
            this.instructorName = faculty.getName();
        }
    }

    public boolean isFull() {
        return enrolledStudentIds.size() >= capacity;
    }

    public boolean isEnrolled(String studentId) {
        return enrolledStudentIds.stream().anyMatch(s -> s.equalsIgnoreCase(studentId));
    }

    public void enroll(String studentId) {
        enrolledStudentIds.add(studentId);
    }

    public boolean drop(String studentId) {
        return enrolledStudentIds.removeIf(s -> s.equalsIgnoreCase(studentId));
    }

    public int getEnrolledCount() { return enrolledStudentIds.size(); }
    public int getAvailableSeats() { return Math.max(0, capacity - enrolledStudentIds.size()); }
    public List<String> getEnrolledStudentIds() { return Collections.unmodifiableList(enrolledStudentIds); }

    public String getCourseCode() { return courseCode; }
    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }
    public int getCredits() { return credits; }
    public void setCredits(int credits) { this.credits = credits; }
    public String getInstructorId() { return instructorId; }
    public String getInstructorName() { return instructorName; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public int getMinSemester() { return minSemester; }
    public void setMinSemester(int minSemester) { this.minSemester = minSemester; }

    public String getSeatsText() {
        return enrolledStudentIds.size() + " / " + capacity;
    }

    @Override
    public String toString() {
        return courseCode + " - " + courseName;
    }
}
