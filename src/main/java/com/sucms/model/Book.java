package com.sucms.model;

import com.sucms.exceptions.BookUnavailableException;

/** A book title in the library with one or more copies. */
public class Book {

    private String isbn;
    private String title;
    private String author;
    private String category;
    private String rackNumber;
    private double price;
    private int totalCopies;
    private int availableCopies;

    /** Default constructor — creates an empty placeholder book. */
    public Book() {
        this("", "Untitled", "Unknown", "General", "-", 0.0, 1);
    }

    /** Parameterized constructor — all copies start as available. */
    public Book(String isbn, String title, String author, String category, String rackNumber,
                double price, int totalCopies) {
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.category = category;
        this.rackNumber = rackNumber;
        this.price = price;
        this.totalCopies = totalCopies;
        this.availableCopies = totalCopies;
    }

    public boolean isAvailable() {
        return availableCopies > 0;
    }

    /** Takes one copy off the shelf. */
    public void issueCopy() throws BookUnavailableException {
        if (!isAvailable()) {
            throw new BookUnavailableException("'" + title + "' is not available — all "
                    + totalCopies + " cop" + (totalCopies == 1 ? "y is" : "ies are") + " issued.");
        }
        availableCopies--;
    }

    /** Puts one copy back on the shelf. */
    public void returnCopy() {
        if (availableCopies < totalCopies) {
            availableCopies++;
        }
    }

    public int getIssuedCopies() {
        return totalCopies - availableCopies;
    }

    /** Changes the total number of copies, keeping the issued count unchanged. */
    public void setTotalCopies(int newTotal) {
        int issued = getIssuedCopies();
        if (newTotal < issued) {
            throw new IllegalArgumentException("Total copies cannot be less than issued copies (" + issued + ")");
        }
        this.totalCopies = newTotal;
        this.availableCopies = newTotal - issued;
    }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getRackNumber() { return rackNumber; }
    public void setRackNumber(String rackNumber) { this.rackNumber = rackNumber; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public int getTotalCopies() { return totalCopies; }
    public int getAvailableCopies() { return availableCopies; }

    public String getCopiesText() {
        return availableCopies + " / " + totalCopies;
    }

    public String getStatus() {
        return isAvailable() ? "Available" : "All issued";
    }

    @Override
    public String toString() {
        return title + " (" + isbn + ")";
    }
}
