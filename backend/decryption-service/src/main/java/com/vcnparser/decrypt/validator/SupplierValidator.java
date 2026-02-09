package com.vcnparser.decrypt.validator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Validates that the supplier on a VCN transaction matches the expected
 * supplier, using a case-insensitive comparison.
 */
@Component
public class SupplierValidator {

    private static final Logger log = LoggerFactory.getLogger(SupplierValidator.class);

    /**
     * Compare two supplier names in a case-insensitive manner.
     *
     * @param expectedSupplier the supplier name from the expected-transaction source
     * @param actualSupplier   the supplier name parsed from the email
     * @return {@code true} if both names are non-null and match ignoring case
     */
    public boolean validate(String expectedSupplier, String actualSupplier) {
        if (expectedSupplier == null || actualSupplier == null) {
            log.warn("Supplier validation failed: one or both values are null "
                    + "(expected={}, actual={})", expectedSupplier, actualSupplier);
            return false;
        }

        boolean valid = expectedSupplier.equalsIgnoreCase(actualSupplier);

        if (valid) {
            log.debug("Supplier validation passed: expected='{}', actual='{}'",
                    expectedSupplier, actualSupplier);
        } else {
            log.warn("Supplier validation FAILED: expected='{}', actual='{}'",
                    expectedSupplier, actualSupplier);
        }

        return valid;
    }
}
