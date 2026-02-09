package com.vcnparser.common.event;

import com.vcnparser.common.model.DecryptedVcnPayload;
import org.springframework.context.ApplicationEvent;

public class VcnDecryptedEvent extends ApplicationEvent {

    private final String transactionId;
    private final DecryptedVcnPayload payload;

    public VcnDecryptedEvent(Object source, String transactionId, DecryptedVcnPayload payload) {
        super(source);
        this.transactionId = transactionId;
        this.payload = payload;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public DecryptedVcnPayload getPayload() {
        return payload;
    }
}
