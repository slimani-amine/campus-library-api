package edu.campus.library;

import org.junit.jupiter.api.Test;

import java.net.http.HttpResponse;

import static edu.campus.library.Api.LIBRARIAN;
import static edu.campus.library.Api.STUDENT;
import static edu.campus.library.Api.assertProblemJson;
import static edu.campus.library.Api.borrow;
import static edu.campus.library.Api.createBook;
import static edu.campus.library.Api.createMember;
import static edu.campus.library.Api.get;
import static edu.campus.library.Api.idOf;
import static edu.campus.library.Api.post;
import static edu.campus.library.Api.request;
import static edu.campus.library.Api.send;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The 8 contract tests of Lab 2. Since Lab 3 they send credentials: books are changed by the
// librarian (STAFF), loans are made and returned by the student (MEMBER).
class LibraryApiTest {

    @Test
    void createValidBookReturns201AndLocation() throws Exception {
        HttpResponse<String> response = post(LIBRARIAN, "/api/books",
                "{\"title\":\"Dune\",\"author\":\"Frank Herbert\",\"isbn\":\"9780441172719\"}");

        assertEquals(201, response.statusCode());
        long id = idOf(response.body());
        String location = response.headers().firstValue("Location").orElse("");
        assertTrue(location.endsWith("/api/books/" + id), "Location was: " + location);
        assertEquals(200, get(location.substring(location.indexOf("/api/"))).statusCode());
    }

    @Test
    void blankTitleReturns400WithProblemDetails() throws Exception {
        HttpResponse<String> response = post(LIBRARIAN, "/api/books",
                "{\"title\":\"  \",\"author\":\"Someone\",\"isbn\":\"9780441172719\"}");

        assertEquals(400, response.statusCode());
        assertProblemJson(response, 400);
        assertTrue(response.body().matches("(?s).*\"errors\"\\s*:\\s*\\[.*\"field\"\\s*:\\s*\"title\".*"),
                "Body was: " + response.body());
    }

    @Test
    void unknownBookIdReturns404() throws Exception {
        HttpResponse<String> response = get("/api/books/999999999");

        assertEquals(404, response.statusCode());
        assertProblemJson(response, 404);
    }

    @Test
    void deleteBookReturns204ThenBookIsGone() throws Exception {
        long bookId = createBook("To Delete");

        HttpResponse<String> response = send(request(LIBRARIAN, "/api/books/" + bookId).DELETE().build());

        assertEquals(204, response.statusCode());
        assertEquals(404, get("/api/books/" + bookId).statusCode());
    }

    @Test
    void borrowAvailableBookReturns201AndBookBecomesUnavailable() throws Exception {
        long bookId = createBook("Borrow Me");
        long memberId = createMember();

        HttpResponse<String> response = borrow(STUDENT, bookId, memberId);

        assertEquals(201, response.statusCode());
        assertTrue(response.body().matches("(?s).*\"bookId\"\\s*:\\s*" + bookId + "\\b.*"), response.body());
        assertFalse(Api.isAvailable(bookId));
    }

    @Test
    void borrowSameBookTwiceReturns409() throws Exception {
        long bookId = createBook("Popular Book");
        assertEquals(201, borrow(STUDENT, bookId, createMember()).statusCode());

        HttpResponse<String> response = borrow(STUDENT, bookId, createMember());

        assertEquals(409, response.statusCode());
        assertProblemJson(response, 409);
    }

    @Test
    void fourthActiveLoanForMemberReturns409() throws Exception {
        long memberId = createMember();
        for (int i = 1; i <= 3; i++) {
            assertEquals(201, borrow(STUDENT, createBook("Book " + i), memberId).statusCode());
        }

        HttpResponse<String> response = borrow(STUDENT, createBook("Book 4"), memberId);

        assertEquals(409, response.statusCode());
        assertProblemJson(response, 409);
    }

    @Test
    void returnLoanReturns200AndBookIsAvailableAgain() throws Exception {
        long bookId = createBook("Return Me");
        long loanId = idOf(borrow(STUDENT, bookId, createMember()).body());

        HttpResponse<String> response = post(STUDENT, "/api/loans/" + loanId + "/return", null);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().matches("(?s).*\"returnedAt\"\\s*:\\s*\"[^\"]+\".*"), response.body());
        assertTrue(Api.isAvailable(bookId));
    }
}
