package com.vcnparser.decrypt.model;

import java.math.BigDecimal;

public record ExpectedTransaction(
    String supplier,
    BigDecimal amount
) {}
