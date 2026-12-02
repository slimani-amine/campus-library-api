package edu.campus.library;

import org.junit.jupiter.api.Test;

import java.net.http.HttpResponse;

import static edu.campus.library.Api.ANONYMOUS;
import static edu.campus.library.Api.LIBRARIAN;
import static edu.campus.library.Api.STUDENT;
import static edu.campus.library.Api.borrow;
import static edu.campus.library.Api.createBook;
import static edu.campus.library.Api.createMember;
import static edu.campus.library.Api.get;
import static edu.campus.library.Api.idOf;
import static edu.campus.library.Api.post;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityTest {

    private static final String NEW_BOOK = "{\"title\":\"Secured\",\"author\":\"Someone\",\"isbn\":\"9780000000000\"}";

    @Test
    void anonymousPostBookReturns401() throws Exception {
        HttpResponse<String> response = post(ANONYMOUS, "/api/books", NEW_BOOK);

        assertEquals(401, response.statusCode());
        assertTrue(response.headers().firstValue("WWW-Authenticate").orElse("").startsWith("Basic"),
                "a 401 must say how to authenticate");
    }

    @Test
    void studentPostBookReturns403() throws Exception {
        assertEquals(403, post(STUDENT, "/api/books", NEW_BOOK).statusCode());
    }

    @Test
    void librarianPostBookReturns201() throws Exception {
        assertEquals(201, post(LIBRARIAN, "/api/books", NEW_BOOK).statusCode());
    }

    @Test
    void studentBorrowReturns201() throws Exception {
        assertEquals(201, borrow(STUDENT, createBook("Student Loan"), createMember()).statusCode());
    }

    // Extra: the programmatic rule. GET stays public, and only STAFF may return someone else's loan.
    @Test
    void onlyStaffMayReturnSomeoneElsesLoan() throws Exception {
        long bookId = createBook("Staff Loan");
        assertEquals(200, get("/api/books/" + bookId).statusCode(), "GET is public");
        long librariansLoan = idOf(borrow(LIBRARIAN, bookId, createMember()).body());
        long studentsLoan = idOf(borrow(STUDENT, createBook("Student Loan 2"), createMember()).body());

        HttpResponse<String> forbidden = post(STUDENT, "/api/loans/" + librariansLoan + "/return", null);
        assertEquals(403, forbidden.statusCode(), forbidden.body());
        Api.assertProblemJson(forbidden, 403);

        assertEquals(200, post(LIBRARIAN, "/api/loans/" + studentsLoan + "/return", null).statusCode());
    }
}
