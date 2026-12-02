package edu.campus.library;

import org.junit.jupiter.api.Test;

import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;

import static edu.campus.library.Api.STUDENT;
import static edu.campus.library.Api.borrow;
import static edu.campus.library.Api.createBook;
import static edu.campus.library.Api.createMember;
import static edu.campus.library.Api.get;
import static edu.campus.library.Api.idOf;
import static edu.campus.library.Api.isAvailable;
import static edu.campus.library.Api.post;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Rollback and messaging proofs. They use /api/test/*, which only exists when the server runs
 * with -Dlibrary.test-endpoints=true.
 */
class TransactionTest {

    @Test
    void runtimeExceptionAfterSetAvailableRollsBackTheBookUpdate() throws Exception {
        long bookId = createBook("Rollback Me");
        long memberId = createMember();

        HttpResponse<String> response = borrowWithFault(bookId, memberId, "UNCHECKED_AFTER_BOOK_UPDATE", false);

        assertEquals(500, response.statusCode(), response.body());
        assertTrue(isAvailable(bookId), "the UPDATE of the book must have been rolled back");
        assertEquals(201, borrow(STUDENT, bookId, memberId).statusCode(), "and the book can still be borrowed");
    }

    @Test
    void checkedExceptionCommitsByDefault() throws Exception {
        long bookId = createBook("Checked Default");

        HttpResponse<String> response = borrowWithFault(bookId, createMember(), "CHECKED_AFTER_BOOK_UPDATE", false);

        assertEquals(500, response.statusCode(), response.body());
        // The default rule: a checked exception does NOT roll back. The half-done state is committed:
        // the book is marked unavailable although no loan was created.
        assertFalse(isAvailable(bookId), "the checked exception should have committed the book update");
    }

    @Test
    void checkedExceptionWithRollbackOnRollsBack() throws Exception {
        long bookId = createBook("Checked RollbackOn");

        HttpResponse<String> response = borrowWithFault(bookId, createMember(), "CHECKED_AFTER_BOOK_UPDATE", true);

        assertEquals(500, response.statusCode(), response.body());
        assertTrue(isAvailable(bookId), "@Transactional(rollbackOn = ...) must roll the book update back");
    }

    @Test
    void successfulLoanDeliversExactlyOneMessage() throws Exception {
        long bookId = createBook("Event On Commit");
        HttpResponse<String> response = borrow(STUDENT, bookId, createMember());
        assertEquals(201, response.statusCode());
        String expected = "loanId=" + idOf(response.body()) + " bookId=" + bookId + " ";

        assertTrue(waitForEvent(expected, Duration.ofSeconds(10)), "listener never received " + expected);
        assertEquals(1, countEvents("bookId=" + bookId + " "));
    }

    @Test
    void rolledBackLoanDeliversNoMessage() throws Exception {
        long bookId = createBook("No Event On Rollback");

        // The JMS send happens inside the transaction, then the transaction fails.
        HttpResponse<String> response = borrowWithFault(bookId, createMember(), "UNCHECKED_AFTER_EVENT", false);
        assertEquals(500, response.statusCode(), response.body());

        // Give a (wrongly) delivered message time to arrive, then check it never did.
        assertFalse(waitForEvent("bookId=" + bookId + " ", Duration.ofSeconds(3)),
                "a message was delivered although the transaction rolled back");
        assertTrue(isAvailable(bookId));
    }

    private static HttpResponse<String> borrowWithFault(long bookId, long memberId, String fault, boolean rollbackOn)
            throws Exception {
        HttpResponse<String> response = post(null, "/api/test/borrow-with-fault?bookId=" + bookId
                + "&memberId=" + memberId + "&fault=" + fault + "&rollbackOn=" + rollbackOn, null);
        requireTestEndpoints(response);
        return response;
    }

    private static boolean waitForEvent(String fragment, Duration timeout) throws Exception {
        Instant deadline = Instant.now().plus(timeout);
        while (Instant.now().isBefore(deadline)) {
            if (countEvents(fragment) > 0) {
                return true;
            }
            Thread.sleep(200);
        }
        return countEvents(fragment) > 0;
    }

    private static long countEvents(String fragment) throws Exception {
        HttpResponse<String> response = get("/api/test/loan-events");
        requireTestEndpoints(response);
        // Messages look like "loanCreated loanId=5 bookId=3 memberId=2": "bookId=3 " cannot match bookId=31.
        return response.body().split(java.util.regex.Pattern.quote(fragment), -1).length - 1;
    }

    private static void requireTestEndpoints(HttpResponse<String> response) {
        if (response.statusCode() == 404 && response.body().contains("Test endpoints are disabled")) {
            throw new IllegalStateException("Start WildFly with -Dlibrary.test-endpoints=true to run TransactionTest");
        }
    }
}
