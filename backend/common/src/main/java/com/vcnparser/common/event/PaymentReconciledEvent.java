package com.vcnparser.common.event;

import org.springframework.context.ApplicationEvent;

public class PaymentReconciledEvent extends ApplicationEvent {

    private final String transactionId;
    private final String invoiceId;

    public PaymentReconciledEvent(Object source, String transactionId, String invoiceId) {
        super(source);
        this.transactionId = transactionId;
        this.invoiceId = invoiceId;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getInvoiceId() {
        return invoiceId;
    }
}
