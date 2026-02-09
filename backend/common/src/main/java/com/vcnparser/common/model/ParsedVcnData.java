package com.vcnparser.common.model;

import java.math.BigDecimal;
import java.time.Instant;

public record ParsedVcnData(
    String transactionRef,
    String encryptedCardNumber,
    String encryptedExpiry,
    String encryptedCvc,
    String issuer,
    String supplier,
    BigDecimal amount,
    Instant emailTimestamp
) {}
