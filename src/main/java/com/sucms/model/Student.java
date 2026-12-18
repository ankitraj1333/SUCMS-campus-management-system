package com.sucms.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A student: can register for courses, borrow books and attend events. */
public class Student extends LibraryMember {

    private String rollNumber;
    private String department;
    private int semester;
    private final ArrayList<AcademicRecord> academicRecords = new ArrayList<>();

    public Student(String userId, String name, String email, String phone, String password,
                   String rollNumber, String department, int semester) {
        super(userId, name, email, phone, password);
        this.rollNumber = rollNumber;
        this.department = department;
        setSemester(semester);
    }

    @Override
    public Role getRole() {
        return Role.STUDENT;
    }

    @Override
    public int getMaxBooksAllowed() {
        return 3;
    }

    @Override
    public int getLoanPeriodDays() {
        return 14;
    }

    // ---------- academic methods ----------

    public void addAcademicRecord(AcademicRecord record) {
        academicRecords.add(record);
    }

    public boolean removeAcademicRecord(String courseCode) {
        return academicRecords.removeIf(r -> r.getCourseCode().equalsIgnoreCase(courseCode));
    }

    public List<AcademicRecord> getAcademicRecords() {
        return Collections.unmodifiableList(academicRecords);
    }

    public List<String> getRegisteredCourseCodes() {
        List<String> codes = new ArrayList<>();
        for (AcademicRecord r : academicRecords) {
            codes.add(r.getCourseCode());
        }
        return codes;
    }

    /** Total credits of all registered courses. */
    public int getTotalCredits() {
        int total = 0;
        for (AcademicRecord r : academicRecords) {
            total += r.getCredits();
        }
        return total;
    }

    /** Credit-weighted average of marks for courses that have been graded (0 if none). */
    public double calculateAverage() {
        double weightedSum = 0;
        int credits = 0;
        for (AcademicRecord r : academicRecords) {
            if (r.isGraded()) {
                weightedSum += r.getMarks() * r.getCredits();
                credits += r.getCredits();
            }
        }
        return credits == 0 ? 0 : weightedSum / credits;
    }

    /** Credit-weighted grade point average on a 10-point scale. */
    public double calculateGpa() {
        double weightedSum = 0;
        int credits = 0;
        for (AcademicRecord r : academicRecords) {
            if (r.isGraded()) {
                weightedSum += r.getGradePoint() * r.getCredits();
                credits += r.getCredits();
            }
        }
        return credits == 0 ? 0 : weightedSum / credits;
    }

    /** Formatted academic record of this student. */
    public String displayRecord() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-8s %-32s %7s %7s %6s%n", "Code", "Course", "Credits", "Marks", "Grade"));
        sb.append("-".repeat(64)).append('\n');
        for (AcademicRecord r : academicRecords) {
            sb.append(String.format("%-8s %-32s %7d %7s %6s%n", r.getCourseCode(), r.getCourseName(),
                    r.getCredits(), r.getMarksText(), r.getGrade()));
        }
        sb.append("-".repeat(64)).append('\n');
        sb.append(String.format("Total credits: %d   Weighted average: %.2f%%   GPA: %.2f%n",
                getTotalCredits(), calculateAverage(), calculateGpa()));
        return sb.toString();
    }

    @Override
    public String displayProfile() {
        return super.displayProfile()
                + String.format("%-14s: %s%n%-14s: %s%n%-14s: %d%n%-14s: %d (%d credits)%n%-14s: %.2f%%%n",
                "Roll Number", rollNumber, "Department", department, "Semester", semester,
                "Courses", academicRecords.size(), getTotalCredits(), "Average", calculateAverage());
    }

    @Override
    public String getDashboardMessage() {
        return String.format("Welcome, %s! Semester %d, %s. You are registered for %d course(s).",
                getName(), semester, department, academicRecords.size());
    }

    // ---------- getters / setters ----------

    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public int getSemester() { return semester; }

    public final void setSemester(int semester) {
        if (semester < 1 || semester > 8) {
            throw new IllegalArgumentException("Semester must be between 1 and 8");
        }
        this.semester = semester;
    }
}
