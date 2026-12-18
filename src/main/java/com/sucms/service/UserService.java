package com.sucms.service;

import com.sucms.exceptions.DuplicateIdException;
import com.sucms.exceptions.InvalidIdException;
import com.sucms.exceptions.InvalidInputException;
import com.sucms.exceptions.UnauthorizedActionException;
import com.sucms.interfaces.Searchable;
import com.sucms.model.Role;
import com.sucms.model.Student;
import com.sucms.model.User;
import com.sucms.util.Validator;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Creating, searching, authenticating and removing users. */
public class UserService implements Searchable<User> {

    private final DataStore store;

    public UserService(DataStore store) {
        this.store = store;
    }

    /** Validates and adds any kind of user (polymorphic parameter). */
    public void addUser(User user) throws DuplicateIdException, InvalidInputException {
        Validator.requireNonBlank(user.getUserId(), "User ID");
        if (!user.getUserId().matches("[A-Za-z0-9]{2,10}")) {
            throw new InvalidInputException("User ID must be 2-10 letters/digits (no spaces).");
        }
        Validator.requireNonBlank(user.getName(), "Name");
        Validator.requireEmail(user.getEmail());
        Validator.requirePhone(user.getPhone());

        synchronized (store.lock) {
            for (User u : store.users) {
                if (u.getUserId().equalsIgnoreCase(user.getUserId())) {
                    throw new DuplicateIdException("User ID '" + user.getUserId() + "' already exists.");
                }
                if (user instanceof Student && u instanceof Student
                        && ((Student) u).getRollNumber().equalsIgnoreCase(((Student) user).getRollNumber())) {
                    throw new DuplicateIdException("Roll number '" + ((Student) user).getRollNumber()
                            + "' is already assigned to " + u.getName() + ".");
                }
            }
            store.users.add(user);
        }
    }

    /** Only an administrator can remove users, and not their own account. */
    public void removeUser(String userId, User performedBy) throws InvalidIdException, UnauthorizedActionException {
        AccessControl.requireRole(performedBy, Role.ADMINISTRATOR);
        if (performedBy.getUserId().equalsIgnoreCase(userId)) {
            throw new UnauthorizedActionException("You cannot remove your own account while logged in.");
        }
        User target = findById(userId);
        synchronized (store.lock) {
            store.users.remove(target);
        }
    }

    @Override
    public User findById(String id) throws InvalidIdException {
        if (id == null || id.isBlank()) {
            throw new InvalidIdException("Please enter a user ID.");
        }
        synchronized (store.lock) {
            for (User u : store.users) {
                if (u.getUserId().equalsIgnoreCase(id.trim())) {
                    return u;
                }
            }
        }
        throw new InvalidIdException("No user found with ID '" + id.trim() + "'.");
    }

    @Override
    public List<User> search(String keyword) {
        String k = keyword == null ? "" : keyword.trim().toLowerCase();
        List<User> result = new ArrayList<>();
        synchronized (store.lock) {
            for (User u : store.users) {
                if (k.isEmpty() || u.getUserId().toLowerCase().contains(k) || u.getName().toLowerCase().contains(k)) {
                    result.add(u);
                }
            }
        }
        return result;
    }

    /** Login check: ID must exist, password must match, role must match. */
    public User authenticate(String userId, String password, Role role)
            throws InvalidIdException, UnauthorizedActionException, InvalidInputException {
        Validator.requireNonBlank(userId, "User ID");
        Validator.requireNonBlank(password, "Password");
        if (role == null) {
            throw new InvalidInputException("Please select your role.");
        }
        User user = findById(userId);
        if (!user.checkPassword(password)) {
            throw new UnauthorizedActionException("Incorrect password for user " + user.getUserId() + ".");
        }
        if (user.getRole() != role) {
            throw new UnauthorizedActionException(user.getUserId() + " is not registered as " + role + ".");
        }
        return user;
    }

    public List<User> getAllUsers() {
        synchronized (store.lock) {
            return new ArrayList<>(store.users);
        }
    }

    /** All users of a particular subclass, e.g. getUsersOfType(Student.class). */
    public <T extends User> List<T> getUsersOfType(Class<T> type) {
        List<T> result = new ArrayList<>();
        synchronized (store.lock) {
            for (User u : store.users) {
                if (type.isInstance(u)) {
                    result.add(type.cast(u));
                }
            }
        }
        return result;
    }

    public Map<Role, Integer> countByRole() {
        Map<Role, Integer> counts = new EnumMap<>(Role.class);
        for (Role r : Role.values()) {
            counts.put(r, 0);
        }
        synchronized (store.lock) {
            for (User u : store.users) {
                counts.merge(u.getRole(), 1, Integer::sum);
            }
        }
        return counts;
    }
}
