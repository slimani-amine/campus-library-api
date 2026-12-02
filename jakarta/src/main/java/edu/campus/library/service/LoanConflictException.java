package edu.campus.library.service;

public class LoanConflictException extends RuntimeException {

    public LoanConflictException(String message) {
        super(message);
    }
}
