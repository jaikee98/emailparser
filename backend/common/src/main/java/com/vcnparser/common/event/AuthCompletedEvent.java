package com.vcnparser.common.event;

import com.vcnparser.common.model.DecryptedVcnPayload;
import org.springframework.context.ApplicationEvent;

public class AuthCompletedEvent extends ApplicationEvent {

    private final String transactionId;
    private final DecryptedVcnPayload payload;
    private final boolean authenticated;

    public AuthCompletedEvent(Object source, String transactionId, DecryptedVcnPayload payload, boolean authenticated) {
        super(source);
        this.transactionId = transactionId;
        this.payload = payload;
        this.authenticated = authenticated;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public DecryptedVcnPayload getPayload() {
        return payload;
    }

    public boolean isAuthenticated() {
        return authenticated;
    }
}
