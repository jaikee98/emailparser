package com.vcnparser.decrypt.validator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Validates that a transaction amount matches the expected value within an
 * acceptable tolerance.
 */
@Component
public class AmountValidator {

    private static final Logger log = LoggerFactory.getLogger(AmountValidator.class);

    /** Maximum acceptable difference between expected and actual amounts. */
    private static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    /**
     * Compare two amounts and return {@code true} when they are equal or
     * differ by no more than the configured tolerance.
     *
     * @param expectedAmount the amount stated in the email / parsed data
     * @param actualAmount   the amount from the expected-transaction source
     * @return {@code true} if the amounts match within tolerance
     */
    public boolean validate(BigDecimal expectedAmount, BigDecimal actualAmount) {
        if (expectedAmount == null || actualAmount == null) {
            log.warn("Amount validation failed: one or both amounts are null "
                    + "(expected={}, actual={})", expectedAmount, actualAmount);
            return false;
        }

        BigDecimal difference = expectedAmount.subtract(actualAmount).abs();
        boolean valid = difference.compareTo(TOLERANCE) <= 0;

        if (valid) {
            log.debug("Amount validation passed: expected={}, actual={}, diff={}",
                    expectedAmount, actualAmount, difference);
        } else {
            log.warn("Amount validation FAILED: expected={}, actual={}, diff={}",
                    expectedAmount, actualAmount, difference);
        }

        return valid;
    }
}
