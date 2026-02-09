package com.vcnparser.sor;

import com.vcnparser.common.event.AuthCompletedEvent;
import com.vcnparser.common.model.DecryptedVcnPayload;
import com.vcnparser.sor.entity.Transaction;
import com.vcnparser.sor.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SystemOfRecordService {

    private static final Logger log = LoggerFactory.getLogger(SystemOfRecordService.class);

    private final TransactionRepository transactionRepository;

    public SystemOfRecordService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @EventListener
    @Transactional
    public void onAuthCompleted(AuthCompletedEvent event) {
        String transactionId = event.getTransactionId();
        DecryptedVcnPayload payload = event.getPayload();

        log.info("Received AuthCompletedEvent for transaction: {}, authenticated: {}", transactionId, event.isAuthenticated());

        if (!event.isAuthenticated()) {
            log.warn("Authentication failed for transaction: {}. Recording as FAILED.", transactionId);
            Transaction transaction = new Transaction();
            transaction.setTransactionId(transactionId);
            transaction.setAmount(payload.amount());
            transaction.setSupplier(payload.supplier());
            transaction.setIssuer(payload.issuer());
            transaction.setStatus("FAILED");
            transactionRepository.save(transaction);
            log.info("Transaction {} saved with status FAILED", transactionId);
            return;
        }

        // Create authorized transaction with masked card number
        String maskedCard = maskCardNumber(payload.cardNumber());
        log.info("Creating AUTHORIZED transaction {} with masked card {}", transactionId, maskedCard);

        Transaction transaction = new Transaction();
        transaction.setTransactionId(transactionId);
        transaction.setMaskedCardNumber(maskedCard);
        transaction.setAmount(payload.amount());
        transaction.setSupplier(payload.supplier());
        transaction.setIssuer(payload.issuer());
        transaction.setStatus("AUTHORIZED");
        transactionRepository.save(transaction);
        log.info("Transaction {} saved with status AUTHORIZED", transactionId);
    }

    private String maskCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.length() < 4) {
            return "****";
        }
        return "****" + cardNumber.substring(cardNumber.length() - 4);
    }
}
