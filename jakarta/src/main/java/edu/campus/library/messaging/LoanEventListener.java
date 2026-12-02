package edu.campus.library.messaging;

import jakarta.ejb.ActivationConfigProperty;
import jakarta.ejb.MessageDriven;
import jakarta.inject.Inject;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.MessageListener;

import java.util.logging.Logger;

/** Consumer (message-driven bean). Runs only for messages whose sending transaction committed. */
@MessageDriven(activationConfig = {
        @ActivationConfigProperty(propertyName = "destinationLookup", propertyValue = LoanEvents.QUEUE),
        @ActivationConfigProperty(propertyName = "destinationType", propertyValue = "jakarta.jms.Queue")
})
public class LoanEventListener implements MessageListener {

    private static final Logger LOG = Logger.getLogger(LoanEventListener.class.getName());

    @Inject
    private LoanEventLog eventLog;

    @Inject
    private LoanMailer mailer;

    @Override
    public void onMessage(Message message) {
        try {
            String body = message.getBody(String.class);
            LOG.info("received '" + body + "'");
            eventLog.record(body);
            mailer.sendConfirmation(body);
        } catch (JMSException e) {
            LOG.warning("Could not read message: " + e);
        }
    }
}
