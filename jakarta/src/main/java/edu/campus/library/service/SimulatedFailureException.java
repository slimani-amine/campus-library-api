package edu.campus.library.service;

/** Checked exception used only by the rollback experiments (test endpoints). */
public class SimulatedFailureException extends Exception {

    public SimulatedFailureException(String message) {
        super(message);
    }
}
