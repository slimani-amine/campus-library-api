package edu.campus.library.api;

import edu.campus.library.domain.Loan;
import edu.campus.library.messaging.LoanEventLog;
import edu.campus.library.service.Fault;
import edu.campus.library.service.LoanService;
import edu.campus.library.service.NotFoundException;
import edu.campus.library.service.SimulatedFailureException;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

/**
 * Endpoints for the rollback and JMS experiments. They answer 404 unless the server was started
 * with -Dlibrary.test-endpoints=true, so they never work in the shipped image.
 */
@Path("/test")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
public class TestSupportResource {

    static final String ENABLED = "library.test-endpoints";

    private LoanService loans;
    private LoanEventLog events;

    protected TestSupportResource() {
    }

    @Inject
    public TestSupportResource(LoanService loans, LoanEventLog events) {
        this.loans = loans;
        this.events = events;
    }

    /** Borrow, but fail at the given point. rollbackOn=true uses the method with the fix. */
    @POST
    @Path("borrow-with-fault")
    public Loan borrowWithFault(@QueryParam("bookId") long bookId, @QueryParam("memberId") long memberId,
                                @QueryParam("fault") Fault fault,
                                @QueryParam("rollbackOn") @DefaultValue("false") boolean rollbackOn)
            throws SimulatedFailureException {
        requireEnabled();
        return rollbackOn
                ? loans.borrowWithFaultRollbackOn(bookId, memberId, fault)
                : loans.borrowWithFault(bookId, memberId, fault);
    }

    @GET
    @Path("loan-events")
    public List<String> loanEvents() {
        requireEnabled();
        return events.received();
    }

    private static void requireEnabled() {
        if (!Boolean.getBoolean(ENABLED)) {
            throw new NotFoundException("Test endpoints are disabled");
        }
    }
}
