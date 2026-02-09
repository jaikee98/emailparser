package com.vcnparser.gateway.controller;

import com.vcnparser.common.event.*;
import com.vcnparser.common.model.WorkflowStage;
import com.vcnparser.common.model.WorkflowStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
public class WorkflowBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(WorkflowBroadcaster.class);
    private final SimpMessagingTemplate messagingTemplate;

    public WorkflowBroadcaster(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @EventListener
    public void onEmailReceived(EmailReceivedEvent event) {
        broadcast(event.getTransactionId(), WorkflowStage.EMAIL_RECEIVED,
                "Email received from " + event.getEmail().from());
    }

    @EventListener
    public void onVcnParsed(VcnParsedEvent event) {
        broadcast(event.getTransactionId(), WorkflowStage.VCN_PARSED,
                "VCN extracted for supplier: " + event.getParsedData().supplier());
    }

    @EventListener
    public void onVcnDecrypted(VcnDecryptedEvent event) {
        String result = event.getPayload().overallResult().name();
        broadcast(event.getTransactionId(), WorkflowStage.VCN_DECRYPTED,
                "Decryption & validation complete: " + result);
    }

    @EventListener
    public void onAuthCompleted(AuthCompletedEvent event) {
        String status = event.isAuthenticated() ? "Authenticated" : "Authentication failed";
        broadcast(event.getTransactionId(), WorkflowStage.AUTH_COMPLETED, status);
    }

    private void broadcast(String transactionId, WorkflowStage stage, String message) {
        WorkflowStatus status = WorkflowStatus.of(transactionId, stage, message);
        log.info("Broadcasting workflow update: txn={}, stage={}", transactionId, stage);
        messagingTemplate.convertAndSend("/topic/workflow/" + transactionId, status);
        messagingTemplate.convertAndSend("/topic/workflow", status);
    }
}
