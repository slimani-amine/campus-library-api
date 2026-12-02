package edu.campus.library.messaging;

import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

/**
 * Simulated 500 ms e-mail, run on a virtual thread. Called from the JMS listener, so it only
 * happens after a commit and never on the HTTP request thread.
 *
 * Why not a container-managed executor? The first version used
 * {@code @ManagedExecutorDefinition(virtual = true)} (Jakarta Concurrency 3.1). WildFly 41 accepts
 * the annotation but treats "virtual" as a hint it does not implement: the task ran on
 * "EE-ManagedExecutorService-...-Thread-1" with isVirtual()=false (see README, Lab 3 answers).
 * So the executor is a plain JDK virtual-thread executor whose lifecycle is owned by this
 * application-scoped bean (created with it, shut down in @PreDestroy).
 */
@ApplicationScoped
public class LoanMailer {

    private static final Logger LOG = Logger.getLogger(LoanMailer.class.getName());

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public void sendConfirmation(String event) {
        String caller = Thread.currentThread().getName();
        executor.submit(() -> {
            try {
                Thread.sleep(500); // pretend to talk to an SMTP server
                LOG.info("e-mail sent for '" + event + "' on " + Thread.currentThread()
                        + " isVirtual()=" + Thread.currentThread().isVirtual()
                        + " (submitted from " + caller + ")");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    @PreDestroy
    void shutdown() {
        executor.shutdown();
    }
}
