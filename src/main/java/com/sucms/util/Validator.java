package com.sucms.util;

import com.sucms.exceptions.InvalidInputException;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/** Reusable input-validation helpers. Each method throws InvalidInputException with a clear message. */
public final class Validator {

    private Validator() {
    }

    public static String requireNonBlank(String value, String field) throws InvalidInputException {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException(field + " is required.");
        }
        return value.trim();
    }

    public static String requireEmail(String email) throws InvalidInputException {
        requireNonBlank(email, "Email");
        if (!email.trim().matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            throw new InvalidInputException("Invalid email address: " + email);
        }
        return email.trim();
    }

    public static String requirePhone(String phone) throws InvalidInputException {
        requireNonBlank(phone, "Phone");
        if (!phone.trim().matches("\\d{10}")) {
            throw new InvalidInputException("Phone number must have exactly 10 digits.");
        }
        return phone.trim();
    }

    public static String requireIsbn(String isbn) throws InvalidInputException {
        requireNonBlank(isbn, "ISBN");
        String digits = isbn.replace("-", "").trim();
        if (!digits.matches("\\d{10}|\\d{13}")) {
            throw new InvalidInputException("ISBN must contain 10 or 13 digits (hyphens allowed).");
        }
        return digits;
    }

    public static int parseInt(String text, String field, int min, int max) throws InvalidInputException {
        requireNonBlank(text, field);
        int value;
        try {
            value = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException(field + " must be a whole number.");
        }
        requireRange(value, min, max, field);
        return value;
    }

    public static double parseDouble(String text, String field, double min, double max) throws InvalidInputException {
        requireNonBlank(text, field);
        double value;
        try {
            value = Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException(field + " must be a number.");
        }
        requireRange(value, min, max, field);
        return value;
    }

    public static void requireRange(double value, double min, double max, String field) throws InvalidInputException {
        if (Double.isNaN(value) || value < min || value > max) {
            throw new InvalidInputException(String.format("%s must be between %s and %s.",
                    field, fmt(min), fmt(max)));
        }
    }

    /** Parses a 24-hour time such as 09:30 or 17:45. */
    public static LocalTime parseTime(String text) throws InvalidInputException {
        requireNonBlank(text, "Time");
        try {
            return LocalTime.parse(text.trim().length() == 4 ? "0" + text.trim() : text.trim());
        } catch (DateTimeParseException e) {
            throw new InvalidInputException("Time must be in 24-hour HH:mm format, e.g. 14:30.");
        }
    }

    private static String fmt(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
    }
}
