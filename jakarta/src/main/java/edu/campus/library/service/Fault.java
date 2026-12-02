package edu.campus.library.service;

/** Where a rollback experiment makes {@link LoanService} fail. Production code always uses NONE. */
public enum Fault {
    NONE,
    /** RuntimeException after book.setAvailable(false), before the loan insert. */
    UNCHECKED_AFTER_BOOK_UPDATE,
    /** Checked exception at the same place. */
    CHECKED_AFTER_BOOK_UPDATE,
    /** RuntimeException after the loan insert and the JMS send. */
    UNCHECKED_AFTER_EVENT
}
