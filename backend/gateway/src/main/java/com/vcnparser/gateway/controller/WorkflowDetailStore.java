package com.vcnparser.gateway.controller;

import com.vcnparser.common.event.*;
import com.vcnparser.common.model.DecryptedVcnPayload;
import com.vcnparser.common.model.IngestedEmail;
import com.vcnparser.common.model.ParsedVcnData;
import com.vcnparser.decrypt.crypto.VcnDecryptor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Captures workflow details for each transaction so the UI can display
 * the raw email, parsed data, and decrypted VCN info.
 */
@Component
public class WorkflowDetailStore {

    private final Map<String, WorkflowDetail> details = new ConcurrentHashMap<>();

    @EventListener
    public void onEmailReceived(EmailReceivedEvent event) {
        WorkflowDetail detail = getOrCreate(event.getTransactionId());
        IngestedEmail email = event.getEmail();
        detail.emailFrom = email.from();
        detail.emailSubject = email.subject();
        detail.emailBodyText = email.bodyText();
        detail.emailBodyHtml = email.bodyHtml();
        detail.emailReceivedAt = email.receivedAt().toString();
    }

    @EventListener
    public void onVcnParsed(VcnParsedEvent event) {
        WorkflowDetail detail = getOrCreate(event.getTransactionId());
        ParsedVcnData parsed = event.getParsedData();
        detail.parsedTransactionRef = parsed.transactionRef();
        detail.parsedEncryptedCardNumber = parsed.encryptedCardNumber();
        detail.parsedEncryptedExpiry = parsed.encryptedExpiry();
        detail.parsedEncryptedCvc = parsed.encryptedCvc();
        detail.parsedSupplier = parsed.supplier();
        detail.parsedAmount = parsed.amount() != null ? parsed.amount().toPlainString() : null;
    }

    @EventListener
    public void onVcnDecrypted(VcnDecryptedEvent event) {
        WorkflowDetail detail = getOrCreate(event.getTransactionId());
        DecryptedVcnPayload payload = event.getPayload();
        detail.decryptedCardNumber = payload.cardNumber() != null
                ? VcnDecryptor.mask(payload.cardNumber()) : null;
        detail.decryptedCardNumberFull = payload.cardNumber();
        detail.decryptedExpiry = payload.expiry();
        detail.decryptedCvc = payload.cvc() != null ? "***" : null;
        detail.decryptedCvcFull = payload.cvc();
        detail.amountValid = payload.amountValid();
        detail.supplierValid = payload.supplierValid();
        detail.notExpired = payload.notExpired();
        detail.validationResult = payload.overallResult().name();
    }

    @EventListener
    public void onAuthCompleted(AuthCompletedEvent event) {
        WorkflowDetail detail = getOrCreate(event.getTransactionId());
        detail.authenticated = event.isAuthenticated();
    }

    public WorkflowDetail get(String transactionId) {
        return details.get(transactionId);
    }

    private WorkflowDetail getOrCreate(String transactionId) {
        return details.computeIfAbsent(transactionId, id -> {
            WorkflowDetail d = new WorkflowDetail();
            d.transactionId = id;
            return d;
        });
    }

    public static class WorkflowDetail {
        public String transactionId;

        // Email
        public String emailFrom;
        public String emailSubject;
        public String emailBodyText;
        public String emailBodyHtml;
        public String emailReceivedAt;

        // Parsed
        public String parsedTransactionRef;
        public String parsedEncryptedCardNumber;
        public String parsedEncryptedExpiry;
        public String parsedEncryptedCvc;
        public String parsedSupplier;
        public String parsedAmount;

        // Decrypted (masked for security)
        public String decryptedCardNumber;
        public String decryptedCardNumberFull;
        public String decryptedExpiry;
        public String decryptedCvc;
        public String decryptedCvcFull;
        public boolean amountValid;
        public boolean supplierValid;
        public boolean notExpired;
        public String validationResult;

        // Auth
        public Boolean authenticated;
    }
}
