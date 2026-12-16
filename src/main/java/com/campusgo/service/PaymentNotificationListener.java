package com.campusgo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PaymentNotificationListener {
    private static final Logger log = LoggerFactory.getLogger(PaymentNotificationListener.class);
    private final JavaMailSender mailSender;

    public PaymentNotificationListener(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void notifyVendor(PaymentCapturedEvent event) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(event.vendorEmail());
        message.setSubject("CampusGo order " + event.orderId() + " payment received");
        String late = event.paymentArrivedAfterCancellation()
                ? " The order had been auto-cancelled, but verified captured payment took precedence; please prepare it."
                : " Please prepare the order when ready.";
        message.setText("Payment of " + event.amountPaise() + " paise received for order " + event.orderId()
                + " at " + event.vendorName() + "." + late);
        try {
            mailSender.send(message);
        } catch (Exception ex) {
            // The payment is already committed; a mail failure must not undo payment state.
            log.error("Payment for order {} was committed but vendor notification to {} failed",
                    event.orderId(), event.vendorEmail(), ex);
        }
    }
}
