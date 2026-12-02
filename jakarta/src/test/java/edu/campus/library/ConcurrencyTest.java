package edu.campus.library;

import org.junit.jupiter.api.Test;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

import static edu.campus.library.Api.STUDENT;
import static edu.campus.library.Api.assertProblemJson;
import static edu.campus.library.Api.borrow;
import static edu.campus.library.Api.createBook;
import static edu.campus.library.Api.createMember;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ConcurrencyTest {

    private static final int REQUESTS = 10;

    @Test
    void tenParallelBorrowsOfTheLastCopyHaveExactlyOneWinner() throws Exception {
        long bookId = createBook("Last Copy");
        List<Long> members = new ArrayList<>(); // ten different members: only the book is contended
        for (int i = 0; i < REQUESTS; i++) {
            members.add(createMember());
        }

        CountDownLatch start = new CountDownLatch(1);
        List<HttpResponse<String>> responses = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(REQUESTS)) {
            List<Future<HttpResponse<String>>> futures = new ArrayList<>();
            for (long memberId : members) {
                futures.add(pool.submit(() -> {
                    start.await(); // release all ten at the same moment
                    return borrow(STUDENT, bookId, memberId);
                }));
            }
            start.countDown();
            for (Future<HttpResponse<String>> future : futures) {
                responses.add(future.get());
            }
        }

        Map<Integer, Long> byStatus = responses.stream()
                .collect(Collectors.groupingBy(HttpResponse::statusCode, Collectors.counting()));
        assertEquals(Map.of(201, 1L, 409, (long) REQUESTS - 1), byStatus, "status codes: " + byStatus);
        responses.stream().filter(r -> r.statusCode() == 409).forEach(r -> assertProblemJson(r, 409));
    }
}
