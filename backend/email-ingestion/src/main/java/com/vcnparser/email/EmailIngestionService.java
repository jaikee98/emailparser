package com.vcnparser.email;

import com.vcnparser.common.event.EmailReceivedEvent;
import com.vcnparser.common.model.IngestedEmail;
import com.vcnparser.email.model.SimulatePaymentRequest;
import com.vcnparser.email.provider.MockEmailProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
public class EmailIngestionService {

    private static final Logger log = LoggerFactory.getLogger(EmailIngestionService.class);

    private final MockEmailProvider mockEmailProvider;
    private final ApplicationEventPublisher eventPublisher;

    public EmailIngestionService(MockEmailProvider mockEmailProvider,
                                 ApplicationEventPublisher eventPublisher) {
        this.mockEmailProvider = mockEmailProvider;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Processes a simulated payment by generating a mock issuer email,
     * fetching it from the provider queue, and publishing an {@link EmailReceivedEvent}.
     *
     * @param request the simulated payment request containing customer, supplier, amount, and issuer info
     * @return a unique transaction ID in the format "TXN-{yyyyMMdd}-{uuid-short}"
     * @throws IllegalStateException if the email could not be fetched after simulation
     */
    public String processSimulatedPayment(SimulatePaymentRequest request) {
        String transactionId = generateTransactionId();
        log.info("Processing simulated payment: transactionId={}, customer={}, supplier={}, amount={}, issuer={}",
                transactionId, request.customerName(), request.supplierName(),
                request.amount(), request.issuerName());

        log.debug("Simulating email via MockEmailProvider for transactionId={}", transactionId);
        mockEmailProvider.simulateEmail(request);

        log.debug("Fetching simulated email from provider queue for transactionId={}", transactionId);
        IngestedEmail email = mockEmailProvider.fetchNextEmail()
                .orElseThrow(() -> {
                    log.error("Failed to fetch simulated email for transactionId={}", transactionId);
                    return new IllegalStateException(
                            "Simulated email could not be fetched for transaction: " + transactionId);
                });

        log.info("Email ingested successfully: transactionId={}, messageId={}, subject={}",
                transactionId, email.messageId(), email.subject());

        EmailReceivedEvent event = new EmailReceivedEvent(this, transactionId, email);
        eventPublisher.publishEvent(event);
        log.info("EmailReceivedEvent published: transactionId={}, messageId={}",
                transactionId, email.messageId());

        return transactionId;
    }

    private String generateTransactionId() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String uuidShort = UUID.randomUUID().toString().substring(0, 8);
        return String.format("TXN-%s-%s", datePart, uuidShort);
    }
}
