package com.vcnparser.common.event;

import com.vcnparser.common.model.ParsedVcnData;
import org.springframework.context.ApplicationEvent;

public class VcnParsedEvent extends ApplicationEvent {

    private final String transactionId;
    private final ParsedVcnData parsedData;

    public VcnParsedEvent(Object source, String transactionId, ParsedVcnData parsedData) {
        super(source);
        this.transactionId = transactionId;
        this.parsedData = parsedData;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public ParsedVcnData getParsedData() {
        return parsedData;
    }
}
