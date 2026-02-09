package com.vcnparser.common.event;

import com.vcnparser.common.model.IngestedEmail;
import org.springframework.context.ApplicationEvent;

public class EmailReceivedEvent extends ApplicationEvent {

    private final IngestedEmail email;
    private final String transactionId;

    public EmailReceivedEvent(Object source, String transactionId, IngestedEmail email) {
        super(source);
        this.transactionId = transactionId;
        this.email = email;
    }

    public IngestedEmail getEmail() {
        return email;
    }

    public String getTransactionId() {
        return transactionId;
    }
}
