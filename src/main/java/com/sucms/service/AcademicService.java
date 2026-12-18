package com.sucms.service;

import com.sucms.exceptions.CourseFullException;
import com.sucms.exceptions.DuplicateIdException;
import com.sucms.exceptions.DuplicateRegistrationException;
import com.sucms.exceptions.InvalidIdException;
import com.sucms.exceptions.InvalidInputException;
import com.sucms.exceptions.SucmsException;
import com.sucms.exceptions.UnauthorizedActionException;
import com.sucms.interfaces.Notifiable;
import com.sucms.interfaces.Registrable;
import com.sucms.interfaces.Searchable;
import com.sucms.model.AcademicRecord;
import com.sucms.model.Course;
import com.sucms.model.Faculty;
import com.sucms.model.NotificationType;
import com.sucms.model.Role;
import com.sucms.model.Student;
import com.sucms.model.User;
import com.sucms.util.Validator;
import java.util.ArrayList;
import java.util.List;

/** Courses, course registration and marks. */
public class AcademicService implements Searchable<Course>, Registrable {

    /** A student may not register for more than this many credits in a semester. */
    public static final int MAX_CREDITS = 24;

    private final DataStore store;
    private final UserService userService;
    private final Notifiable notifier;

    public AcademicService(DataStore store, UserService userService, Notifiable notifier) {
        this.store = store;
        this.userService = userService;
        this.notifier = notifier;
    }

    // ------------------------------------------------------------------ courses

    public void addCourse(Course course, User performedBy)
            throws DuplicateIdException, InvalidInputException, UnauthorizedActionException {
        AccessControl.requireRole(performedBy, Role.ADMINISTRATOR, Role.FACULTY);
        Validator.requireNonBlank(course.getCourseCode(), "Course code");
        Validator.requireNonBlank(course.getCourseName(), "Course name");
        Validator.requireRange(course.getCredits(), 1, 6, "Credits");
        Validator.requireRange(course.getCapacity(), 1, 500, "Capacity");
        Validator.requireRange(course.getMinSemester(), 1, 8, "Minimum semester");

        // a faculty member who adds a course becomes its instructor
        if (performedBy instanceof Faculty && course.getInstructorId().isEmpty()) {
            course.assignInstructor((Faculty) performedBy);
        }
        synchronized (store.lock) {
            for (Course c : store.courses) {
                if (c.getCourseCode().equalsIgnoreCase(course.getCourseCode())) {
                    throw new DuplicateIdException("Course code '" + course.getCourseCode() + "' already exists.");
                }
            }
            store.courses.add(course);
        }
        if (!course.getInstructorId().isEmpty()) {
            try {
                User u = userService.findById(course.getInstructorId());
                if (u instanceof Faculty) {
                    ((Faculty) u).addCourseHandled(course.getCourseCode());
                }
            } catch (InvalidIdException ignored) {
                // instructor no longer exists – course stays unassigned
            }
        }
    }

    @Override
    public Course findById(String code) throws InvalidIdException {
        if (code == null || code.isBlank()) {
            throw new InvalidIdException("Please select or enter a course code.");
        }
        synchronized (store.lock) {
            for (Course c : store.courses) {
                if (c.getCourseCode().equalsIgnoreCase(code.trim())) {
                    return c;
                }
            }
        }
        throw new InvalidIdException("No course found with code '" + code.trim() + "'.");
    }

    @Override
    public List<Course> search(String keyword) {
        String k = keyword == null ? "" : keyword.trim().toLowerCase();
        List<Course> result = new ArrayList<>();
        synchronized (store.lock) {
            for (Course c : store.courses) {
                if (k.isEmpty() || c.getCourseCode().toLowerCase().contains(k)
                        || c.getCourseName().toLowerCase().contains(k)
                        || c.getInstructorName().toLowerCase().contains(k)) {
                    result.add(c);
                }
            }
        }
        return result;
    }

    /** Same as {@link #search(String)}; name used in the project statement. */
    public List<Course> searchCourse(String keyword) {
        return search(keyword);
    }

    public List<Course> getAllCourses() {
        return search("");
    }

    public List<Course> getCoursesForFaculty(String facultyId) {
        List<Course> result = new ArrayList<>();
        for (Course c : getAllCourses()) {
            if (c.getInstructorId().equalsIgnoreCase(facultyId)) {
                result.add(c);
            }
        }
        return result;
    }

    // ------------------------------------------------------------ registration

    /** Registers a student for a course after checking all rules. */
    public String registerCourse(String studentId, String courseCode) throws SucmsException {
        User user = userService.findById(studentId);
        if (!(user instanceof Student)) {
            throw new UnauthorizedActionException("Only students can register for courses.");
        }
        Student student = (Student) user;
        Course course = findById(courseCode);

        synchronized (store.lock) {
            if (course.isEnrolled(student.getUserId())) {
                throw new DuplicateRegistrationException(student.getName() + " is already registered for "
                        + course.getCourseCode() + ".");
            }
            if (course.isFull()) {
                throw new CourseFullException(course.getCourseCode() + " is full (" + course.getCapacity()
                        + " seats).");
            }
            if (student.getSemester() < course.getMinSemester()) {
                throw new InvalidInputException("Not eligible: " + course.getCourseCode()
                        + " requires semester " + course.getMinSemester() + " or above.");
            }
            if (student.getTotalCredits() + course.getCredits() > MAX_CREDITS) {
                throw new InvalidInputException("Credit limit exceeded: maximum " + MAX_CREDITS
                        + " credits per semester (current " + student.getTotalCredits() + ").");
            }
            course.enroll(student.getUserId());
            AcademicRecord record = new AcademicRecord(student, course);
            student.addAcademicRecord(record);
            store.academicRecords.add(record);
        }
        notifier.sendNotification(student.getUserId(),
                "Course registration successful: " + course, NotificationType.COURSE);
        return student.getName() + " registered for " + course + ".";
    }

    @Override
    public String register(String participantId, String targetId) throws SucmsException {
        return registerCourse(participantId, targetId);
    }

    /** Drops a course. Not allowed once marks have been entered. */
    @Override
    public void cancelRegistration(String studentId, String courseCode) throws SucmsException {
        User user = userService.findById(studentId);
        Course course = findById(courseCode);
        if (!(user instanceof Student) || !course.isEnrolled(studentId)) {
            throw new InvalidIdException(studentId + " is not registered for " + course.getCourseCode() + ".");
        }
        Student student = (Student) user;
        synchronized (store.lock) {
            AcademicRecord record = findRecord(student, course.getCourseCode());
            if (record != null && record.isGraded()) {
                throw new InvalidInputException("Cannot drop " + course.getCourseCode()
                        + ": marks have already been awarded.");
            }
            course.drop(studentId);
            student.removeAcademicRecord(course.getCourseCode());
            store.academicRecords.remove(record);
        }
        notifier.sendNotification(studentId, "You dropped the course " + course, NotificationType.COURSE);
    }

    @Override
    public boolean isRegistered(String participantId, String targetId) {
        try {
            return findById(targetId).isEnrolled(participantId);
        } catch (InvalidIdException e) {
            return false;
        }
    }

    // ------------------------------------------------------------------- marks

    /** Faculty (only for courses they teach) or admin can enter marks. */
    public void enterMarks(String studentId, String courseCode, double marks, User performedBy)
            throws SucmsException {
        AccessControl.requireRole(performedBy, Role.FACULTY, Role.ADMINISTRATOR);
        Course course = findById(courseCode);
        if (performedBy instanceof Faculty && !((Faculty) performedBy).handlesCourse(course.getCourseCode())) {
            throw new UnauthorizedActionException("You can only enter marks for courses you teach. "
                    + course.getCourseCode() + " is taught by " + course.getInstructorName() + ".");
        }
        User user = userService.findById(studentId);
        if (!(user instanceof Student)) {
            throw new InvalidIdException(studentId + " is not a student.");
        }
        synchronized (store.lock) {
            AcademicRecord record = findRecord((Student) user, course.getCourseCode());
            if (record == null) {
                throw new InvalidIdException(user.getName() + " is not registered for " + course.getCourseCode() + ".");
            }
            record.setMarks(marks); // throws InvalidInputException if not 0..100
        }
        notifier.sendNotification(studentId, String.format("Marks updated for %s: %.1f",
                course.getCourseCode(), marks), NotificationType.COURSE);
    }

    public List<AcademicRecord> getRecordsForStudent(String studentId) throws InvalidIdException {
        User user = userService.findById(studentId);
        if (!(user instanceof Student)) {
            throw new InvalidIdException(studentId + " is not a student.");
        }
        synchronized (store.lock) {
            return new ArrayList<>(((Student) user).getAcademicRecords());
        }
    }

    public List<AcademicRecord> getRecordsForCourse(String courseCode) {
        List<AcademicRecord> result = new ArrayList<>();
        synchronized (store.lock) {
            for (AcademicRecord r : store.academicRecords) {
                if (r.getCourseCode().equalsIgnoreCase(courseCode)) {
                    result.add(r);
                }
            }
        }
        return result;
    }

    public List<AcademicRecord> getAllRecords() {
        synchronized (store.lock) {
            return new ArrayList<>(store.academicRecords);
        }
    }

    private AcademicRecord findRecord(Student student, String courseCode) {
        for (AcademicRecord r : student.getAcademicRecords()) {
            if (r.getCourseCode().equalsIgnoreCase(courseCode)) {
                return r;
            }
        }
        return null;
    }
}
