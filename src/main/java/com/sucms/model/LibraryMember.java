package com.sucms.model;

/**
 * Intermediate abstract class for users who can borrow books
 * (User -> LibraryMember -> Student / Faculty).
 * Each kind of member has its own borrowing limits.
 */
public abstract class LibraryMember extends User {

    protected LibraryMember(String userId, String name, String email, String phone, String password) {
        super(userId, name, email, phone, password);
    }

    /** Maximum number of books this member may hold at once. */
    public abstract int getMaxBooksAllowed();

    /** Number of days a book may be kept before it is overdue. */
    public abstract int getLoanPeriodDays();

    @Override
    public String displayProfile() {
        return super.displayProfile()
                + String.format("%-14s: %d books / %d days%n", "Library Limit", getMaxBooksAllowed(), getLoanPeriodDays());
    }
}
