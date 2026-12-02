package edu.campus.library.messaging;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Messages the listener received, so a black-box test can check delivery (test endpoints only). */
@ApplicationScoped
public class LoanEventLog {

    private final List<String> received = new CopyOnWriteArrayList<>();

    public void record(String message) {
        received.add(message);
    }

    public List<String> received() {
        return List.copyOf(received);
    }
}
