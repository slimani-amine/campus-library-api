package edu.campus.library.service;

import edu.campus.library.domain.Book;
import edu.campus.library.domain.Loan;
import edu.campus.library.messaging.LoanEvents;
import edu.campus.library.repository.Books;
import edu.campus.library.repository.Loans;
import edu.campus.library.repository.Members;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.security.enterprise.SecurityContext;
import jakarta.transaction.Transactional;

import java.security.Principal;
import java.time.Clock;
import java.time.Instant;

// Request-scoped: the generated Jakarta Data repositories (Books_, Members_, Loans_) are @Dependent
// and each holds one Hibernate StatelessSession, which is not thread-safe. A request-scoped service
// gets its own repository instances, so a session is never shared by two requests at once.
@RequestScoped
@Logged
public class LoanService {

    static final int MAX_ACTIVE_LOANS = 3;

    private Books books;
    private Members members;
    private Loans loans;
    private LoanEvents events;
    private SecurityContext security;
    private Clock clock;

    protected LoanService() {
    }

    @Inject
    public LoanService(Books books, Members members, Loans loans, LoanEvents events,
                       SecurityContext security, Clock clock) {
        this.books = books;
        this.members = members;
        this.loans = loans;
        this.events = events;
        this.security = security;
        this.clock = clock;
    }

    /**
     * One transaction: the book update, the loan insert and the JMS message commit together or
     * not at all. Two parallel calls for the same book cannot both win: the second UPDATE of the
     * book row finds a newer @Version and fails (OptimisticLockingFailureException, mapped to 409).
     */
    @Transactional
    public Loan borrow(long bookId, long memberId) {
        try {
            return borrow(bookId, memberId, Fault.NONE);
        } catch (SimulatedFailureException e) {
            throw new IllegalStateException("Fault.NONE never throws", e);
        }
    }

    /** Rollback experiment with the default rules: unchecked rolls back, checked commits. */
    @Transactional
    public Loan borrowWithFault(long bookId, long memberId, Fault fault) throws SimulatedFailureException {
        return borrow(bookId, memberId, fault);
    }

    /** Same experiment, with the one-line fix for the checked case. */
    @Transactional(rollbackOn = SimulatedFailureException.class)
    public Loan borrowWithFaultRollbackOn(long bookId, long memberId, Fault fault) throws SimulatedFailureException {
        return borrow(bookId, memberId, fault);
    }

    // Private on purpose: it always runs inside the transaction of the public method that called
    // it through the CDI proxy. Annotating it would change nothing (self-invocation bypasses the proxy).
    private Loan borrow(long bookId, long memberId, Fault fault) throws SimulatedFailureException {
        Book book = books.findById(bookId)
                .orElseThrow(() -> new NotFoundException("Book " + bookId + " does not exist"));
        members.findById(memberId)
                .orElseThrow(() -> new NotFoundException("Member " + memberId + " does not exist"));

        if (!book.isAvailable()) {
            throw new LoanConflictException("Book " + bookId + " is already on loan");
        }
        if (loans.countActiveByMember(memberId) >= MAX_ACTIVE_LOANS) {
            throw new LoanConflictException("Member " + memberId + " already has " + MAX_ACTIVE_LOANS + " active loans");
        }

        book.setAvailable(false);
        books.update(book); // UPDATE book ... WHERE id = ? AND version = ?

        if (fault == Fault.UNCHECKED_AFTER_BOOK_UPDATE) {
            throw new IllegalStateException("Simulated failure after book.setAvailable(false), book " + bookId);
        }
        if (fault == Fault.CHECKED_AFTER_BOOK_UPDATE) {
            throw new SimulatedFailureException("Simulated checked failure after book.setAvailable(false), book " + bookId);
        }

        Loan loan = loans.insert(new Loan(bookId, memberId, Instant.now(clock), callerName()));
        events.loanCreated(loan); // joins the JTA transaction: delivered only on commit

        if (fault == Fault.UNCHECKED_AFTER_EVENT) {
            throw new IllegalStateException("Simulated failure after the JMS send, book " + bookId);
        }
        return loan;
    }

    @Transactional
    public Loan giveBack(long loanId) {
        Loan loan = loans.findById(loanId)
                .orElseThrow(() -> new NotFoundException("Loan " + loanId + " does not exist"));

        // Programmatic rule (web.xml cannot say it: it depends on who created this loan).
        if (!security.isCallerInRole("STAFF") && !isCaller(loan.getBorrowedBy())) {
            throw new AccessDeniedException("Only STAFF may return a loan for someone else");
        }
        if (!loan.active()) {
            throw new LoanConflictException("Loan " + loanId + " was already returned");
        }

        loan.setReturnedAt(Instant.now(clock));
        Loan returned = loans.update(loan);
        books.findById(loan.getBookId()).ifPresent(book -> {
            book.setAvailable(true);
            books.update(book);
        });
        return returned;
    }

    private String callerName() {
        Principal caller = security.getCallerPrincipal();
        return caller == null ? null : caller.getName();
    }

    private boolean isCaller(String name) {
        return name != null && name.equals(callerName());
    }
}
