package com.sucms.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** One copy of a book issued to one library member. */
public class IssueRecord {

    private final String issueId;
    private final Book book;
    private final LibraryMember member;
    private final LocalDate issueDate;
    private final LocalDate dueDate;
    private LocalDate returnDate;
    private double fineCharged;

    public IssueRecord(String issueId, Book book, LibraryMember member, LocalDate issueDate) {
        this.issueId = issueId;
        this.book = book;
        this.member = member;
        this.issueDate = issueDate;
        this.dueDate = issueDate.plusDays(member.getLoanPeriodDays());
    }

    public boolean isReturned() {
        return returnDate != null;
    }

    /** Days late as of the given date (or as of the return date if already returned). */
    public long getDaysOverdue(LocalDate asOf) {
        LocalDate end = isReturned() ? returnDate : asOf;
        long days = ChronoUnit.DAYS.between(dueDate, end);
        return Math.max(0, days);
    }

    public boolean isOverdue(LocalDate asOf) {
        return !isReturned() && asOf.isAfter(dueDate);
    }

    public void markReturned(LocalDate date, double fine) {
        this.returnDate = date;
        this.fineCharged = fine;
    }

    public String getStatus() {
        if (isReturned()) return "Returned";
        return isOverdue(LocalDate.now()) ? "OVERDUE" : "Issued";
    }

    public String getIssueId() { return issueId; }
    public Book getBook() { return book; }
    public LibraryMember getMember() { return member; }
    public String getMemberId() { return member.getUserId(); }
    public String getMemberName() { return member.getName(); }
    public String getIsbn() { return book.getIsbn(); }
    public String getBookTitle() { return book.getTitle(); }
    public LocalDate getIssueDate() { return issueDate; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public double getFineCharged() { return fineCharged; }
}
