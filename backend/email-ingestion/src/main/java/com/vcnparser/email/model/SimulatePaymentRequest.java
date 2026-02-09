package com.vcnparser.email.model;

import java.math.BigDecimal;

public record SimulatePaymentRequest(
    String customerName,
    String supplierName,
    BigDecimal amount,
    String issuerName
) {}
