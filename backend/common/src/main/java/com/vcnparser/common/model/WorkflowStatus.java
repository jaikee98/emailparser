package com.vcnparser.common.model;

import java.time.Instant;

public record WorkflowStatus(
    String transactionId,
    WorkflowStage stage,
    String message,
    Instant timestamp
) {
    public static WorkflowStatus of(String transactionId, WorkflowStage stage, String message) {
        return new WorkflowStatus(transactionId, stage, message, Instant.now());
    }
}
