package edu.campus.library.messaging;

import edu.campus.library.domain.Loan;
import jakarta.annotation.Resource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.jms.JMSContext;
import jakarta.jms.JMSDestinationDefinition;
import jakarta.jms.Queue;

import java.util.logging.Logger;

/**
 * Producer. The injected JMSContext uses the platform's default (XA) connection factory, so a
 * send made inside a JTA transaction is only handed to the broker when that transaction commits.
 * Needs the Platform profile: in WildFly that is standalone-full.xml.
 */
@JMSDestinationDefinition(
        name = LoanEvents.QUEUE,
        interfaceName = "jakarta.jms.Queue",
        destinationName = "LoanEventsQueue")
@ApplicationScoped
public class LoanEvents {

    public static final String QUEUE = "java:/jms/queue/LoanEvents";

    private static final Logger LOG = Logger.getLogger(LoanEvents.class.getName());

    @Inject
    private JMSContext context;

    @Resource(lookup = QUEUE)
    private Queue queue;

    public void loanCreated(Loan loan) {
        String message = "loanCreated loanId=" + loan.getId() + " bookId=" + loan.getBookId()
                + " memberId=" + loan.getMemberId();
        context.createProducer().send(queue, message);
        LOG.info("sent '" + message + "' (delivered only if the transaction commits)");
    }
}
