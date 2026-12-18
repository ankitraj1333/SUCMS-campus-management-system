package com.sucms.model;

import java.util.Objects;

/**
 * Abstract parent of every user in the system.
 * <p>
 * Demonstrates: abstraction (abstract methods), encapsulation (private fields
 * with getters/controlled setters), constructors, and is the root of the
 * inheritance hierarchy used for runtime polymorphism.
 */
public abstract class User {

    private final String userId;
    private String name;
    private String email;
    private String phone;
    private String password;

    protected User(String userId, String name, String email, String phone, String password) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.password = password;
    }

    // ---------- abstract methods: every subclass MUST implement ----------

    /** The role of this user. */
    public abstract Role getRole();

    /** Message shown at the top of the user's dashboard (overridden per role). */
    public abstract String getDashboardMessage();

    // ---------- overridable behaviour ----------

    /** Profile text. Subclasses override and extend this (runtime polymorphism). */
    public String displayProfile() {
        return String.format("%-14s: %s%n%-14s: %s%n%-14s: %s%n%-14s: %s%n%-14s: %s%n",
                "User ID", userId, "Name", name, "Role", getRole(), "Email", email, "Phone", phone);
    }

    // ---------- encapsulated access ----------

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name cannot be empty");
        }
        this.name = name.trim();
    }

    public void setEmail(String email) { this.email = email; }
    public void setPhone(String phone) { this.phone = phone; }

    /** Password is never exposed through a getter — it can only be checked. */
    public boolean checkPassword(String attempt) {
        return password != null && password.equals(attempt);
    }

    public void changePassword(String oldPassword, String newPassword) {
        if (!checkPassword(oldPassword)) {
            throw new IllegalArgumentException("Old password is incorrect");
        }
        this.password = newPassword;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User)) return false;
        return userId.equalsIgnoreCase(((User) o).userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId.toUpperCase());
    }

    @Override
    public String toString() {
        return userId + " - " + name;
    }
}
