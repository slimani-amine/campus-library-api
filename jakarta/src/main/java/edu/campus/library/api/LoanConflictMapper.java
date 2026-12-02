package edu.campus.library.api;

import edu.campus.library.service.LoanConflictException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class LoanConflictMapper implements ExceptionMapper<LoanConflictException> {

    @Override
    public Response toResponse(LoanConflictException exception) {
        return Problems.response(Response.Status.CONFLICT, exception.getMessage());
    }
}
