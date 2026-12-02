package edu.campus.library.service;

/** A rule that needs the data (not just the URL and the role) refused the caller: HTTP 403. */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
