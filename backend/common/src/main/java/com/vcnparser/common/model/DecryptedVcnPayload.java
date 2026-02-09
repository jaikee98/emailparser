package com.vcnparser.common.model;

import java.math.BigDecimal;

public record DecryptedVcnPayload(
    String transactionRef,
    String cardNumber,
    String expiry,
    String cvc,
    String issuer,
    String supplier,
    BigDecimal amount,
    boolean amountValid,
    boolean supplierValid,
    boolean notExpired,
    ValidationResult overallResult
) {}
