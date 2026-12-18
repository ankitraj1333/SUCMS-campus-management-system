package com.sucms.model;

import com.sucms.exceptions.InvalidInputException;

/** Marks of one student in one registered course. */
public class AcademicRecord {

    public static final double NOT_GRADED = -1;

    private final Student student;
    private final Course course;
    private double marks = NOT_GRADED;

    public AcademicRecord(Student student, Course course) {
        this.student = student;
        this.course = course;
    }

    public boolean isGraded() {
        return marks >= 0;
    }

    /** Sets marks out of 100. */
    public void setMarks(double marks) throws InvalidInputException {
        if (Double.isNaN(marks) || marks < 0 || marks > 100) {
            throw new InvalidInputException("Marks must be between 0 and 100 (entered: " + marks + ")");
        }
        this.marks = marks;
    }

    public double getMarks() { return marks; }

    public String getMarksText() {
        return isGraded() ? String.format("%.1f", marks) : "-";
    }

    /** Letter grade on the university's 10-point scale. */
    public String getGrade() {
        if (!isGraded()) return "-";
        if (marks >= 90) return "O";
        if (marks >= 80) return "A+";
        if (marks >= 70) return "A";
        if (marks >= 60) return "B+";
        if (marks >= 50) return "B";
        if (marks >= 40) return "C";
        return "F";
    }

    public int getGradePoint() {
        switch (getGrade()) {
            case "O": return 10;
            case "A+": return 9;
            case "A": return 8;
            case "B+": return 7;
            case "B": return 6;
            case "C": return 5;
            default: return 0;
        }
    }

    public Student getStudent() { return student; }
    public Course getCourse() { return course; }
    public String getStudentId() { return student.getUserId(); }
    public String getStudentName() { return student.getName(); }
    public String getCourseCode() { return course.getCourseCode(); }
    public String getCourseName() { return course.getCourseName(); }
    public int getCredits() { return course.getCredits(); }
}
