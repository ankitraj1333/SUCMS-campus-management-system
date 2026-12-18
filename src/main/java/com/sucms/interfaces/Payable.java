package com.sucms.interfaces;

/**
 * Anything that has an amount to be paid (e.g. an event registration fee).
 */
public interface Payable {

    /** Amount payable in rupees. */
    double calculateAmount();

    /** Human readable payment summary. */
    String getPaymentSummary();
}
