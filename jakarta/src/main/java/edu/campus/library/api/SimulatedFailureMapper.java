package edu.campus.library.api;

import edu.campus.library.service.SimulatedFailureException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class SimulatedFailureMapper implements ExceptionMapper<SimulatedFailureException> {

    @Override
    public Response toResponse(SimulatedFailureException exception) {
        return Problems.response(Response.Status.INTERNAL_SERVER_ERROR, exception.getMessage());
    }
}
