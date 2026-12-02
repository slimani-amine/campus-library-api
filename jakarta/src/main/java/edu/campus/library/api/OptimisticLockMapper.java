package edu.campus.library.api;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * The losers of a race on the same row. Jakarta Data repositories throw
 * jakarta.data.exceptions.OptimisticLockingFailureException; plain JPA throws
 * jakarta.persistence.OptimisticLockException. Both mean "someone changed it first": 409.
 */
public final class OptimisticLockMapper {

    private static final String DETAIL = "The book was changed by another request at the same time; reload and try again";

    private OptimisticLockMapper() {
    }

    @Provider
    public static class Data implements ExceptionMapper<jakarta.data.exceptions.OptimisticLockingFailureException> {
        @Override
        public Response toResponse(jakarta.data.exceptions.OptimisticLockingFailureException exception) {
            return Problems.response(Response.Status.CONFLICT, DETAIL);
        }
    }

    @Provider
    public static class Jpa implements ExceptionMapper<jakarta.persistence.OptimisticLockException> {
        @Override
        public Response toResponse(jakarta.persistence.OptimisticLockException exception) {
            return Problems.response(Response.Status.CONFLICT, DETAIL);
        }
    }
}
