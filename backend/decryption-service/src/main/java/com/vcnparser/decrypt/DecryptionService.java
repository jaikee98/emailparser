package com.vcnparser.decrypt;

import com.vcnparser.common.event.VcnDecryptedEvent;
import com.vcnparser.common.event.VcnParsedEvent;
import com.vcnparser.common.exception.VcnDecryptionException;
import com.vcnparser.common.model.DecryptedVcnPayload;
import com.vcnparser.common.model.ParsedVcnData;
import com.vcnparser.common.model.ValidationResult;
import com.vcnparser.decrypt.crypto.VcnDecryptor;
import com.vcnparser.decrypt.validator.AmountValidator;
import com.vcnparser.decrypt.validator.SupplierValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;

/**
 * Orchestrates decryption and validation of parsed VCN data.
 *
 * <p>Listens for {@link VcnParsedEvent} instances, decrypts the encrypted
 * card fields, validates amount / supplier / expiry, and publishes a
 * {@link VcnDecryptedEvent} with the result.</p>
 *
 * <p><b>Security:</b> Decrypted card numbers are NEVER written to logs or
 * persisted.  Only masked values (e.g. {@code ****1234}) appear in log
 * output.</p>
 */
@Service
public class DecryptionService {

    private static final Logger log = LoggerFactory.getLogger(DecryptionService.class);

    /**
     * Formatter for expiry dates in {@code MM/yy} format.
     */
    private static final DateTimeFormatter EXPIRY_FORMATTER =
            DateTimeFormatter.ofPattern("MM/yy");

    private final VcnDecryptor vcnDecryptor;
    private final AmountValidator amountValidator;
    private final SupplierValidator supplierValidator;
    private final ApplicationEventPublisher eventPublisher;

    public DecryptionService(VcnDecryptor vcnDecryptor,
                             AmountValidator amountValidator,
                             SupplierValidator supplierValidator,
                             ApplicationEventPublisher eventPublisher) {
        this.vcnDecryptor = vcnDecryptor;
        this.amountValidator = amountValidator;
        this.supplierValidator = supplierValidator;
        this.eventPublisher = eventPublisher;
    }

    // ------------------------------------------------------------------
    // Event handling
    // ------------------------------------------------------------------

    /**
     * Handle a {@link VcnParsedEvent} by decrypting the card fields,
     * running validations, and publishing a {@link VcnDecryptedEvent}.
     */
    @EventListener
    public void onVcnParsed(VcnParsedEvent event) {
        String transactionId = event.getTransactionId();
        ParsedVcnData parsed = event.getParsedData();

        log.info("Received VcnParsedEvent: transactionId={}, transactionRef={}",
                transactionId, parsed.transactionRef());

        DecryptedVcnPayload payload = processDecryption(transactionId, parsed);

        VcnDecryptedEvent decryptedEvent =
                new VcnDecryptedEvent(this, transactionId, payload);
        eventPublisher.publishEvent(decryptedEvent);

        log.info("VcnDecryptedEvent published: transactionId={}, overallResult={}",
                transactionId, payload.overallResult());
    }

    // ------------------------------------------------------------------
    // Core processing
    // ------------------------------------------------------------------

    /**
     * Decrypt encrypted fields, run validations, and build the result
     * payload.  If decryption fails entirely, the payload is returned with
     * {@link ValidationResult#DECRYPTION_FAILED}.
     */
    private DecryptedVcnPayload processDecryption(String transactionId,
                                                   ParsedVcnData parsed) {
        // --- Step 1: Decrypt fields ---
        String cardNumber;
        String expiry;
        String cvc;

        try {
            log.info("Step 1/4 - Decrypting card fields for transactionId={}", transactionId);
            DecryptedFields fields = decryptFields(parsed);
            cardNumber = fields.cardNumber();
            expiry = fields.expiry();
            cvc = fields.cvc();
            log.info("Decryption complete for transactionId={}: card={}",
                    transactionId, VcnDecryptor.mask(cardNumber));
        } catch (VcnDecryptionException e) {
            log.error("Decryption FAILED for transactionId={}: {}", transactionId, e.getMessage());
            return buildFailedPayload(parsed, ValidationResult.DECRYPTION_FAILED);
        }

        // --- Step 2: Validate amount ---
        log.info("Step 2/4 - Validating amount for transactionId={}", transactionId);
        boolean amountValid = validateAmount(parsed);

        // --- Step 3: Validate supplier ---
        log.info("Step 3/4 - Validating supplier for transactionId={}", transactionId);
        boolean supplierValid = validateSupplier(parsed);

        // --- Step 4: Check expiry ---
        log.info("Step 4/4 - Checking expiry for transactionId={}", transactionId);
        boolean notExpired = checkExpiry(expiry);

        // --- Determine overall result ---
        ValidationResult overallResult =
                determineOverallResult(amountValid, supplierValid, notExpired);

        log.info("Validation summary for transactionId={}: amountValid={}, supplierValid={}, "
                        + "notExpired={}, overallResult={}",
                transactionId, amountValid, supplierValid, notExpired, overallResult);

        return new DecryptedVcnPayload(
                parsed.transactionRef(),
                cardNumber,
                expiry,
                cvc,
                parsed.issuer(),
                parsed.supplier(),
                parsed.amount(),
                amountValid,
                supplierValid,
                notExpired,
                overallResult
        );
    }

    // ------------------------------------------------------------------
    // Decryption helpers
    // ------------------------------------------------------------------

    /**
     * Decrypt the three card fields from the parsed data.
     *
     * <p>If all three fields ({@code encryptedCardNumber},
     * {@code encryptedExpiry}, {@code encryptedCvc}) are present, each is
     * decrypted individually.  If only the card-number field is present, it
     * may contain a compound block produced by the mock email provider.  In
     * that case the compound payload is parsed into its constituent parts.</p>
     */
    private DecryptedFields decryptFields(ParsedVcnData parsed) {
        boolean hasExpiry = parsed.encryptedExpiry() != null
                && !parsed.encryptedExpiry().isBlank();
        boolean hasCvc = parsed.encryptedCvc() != null
                && !parsed.encryptedCvc().isBlank();

        if (hasExpiry && hasCvc) {
            // All three fields encrypted separately
            log.debug("Decrypting three separate encrypted fields");
            String cardNumber = vcnDecryptor.decrypt(parsed.encryptedCardNumber());
            String expiry = vcnDecryptor.decrypt(parsed.encryptedExpiry());
            String cvc = vcnDecryptor.decrypt(parsed.encryptedCvc());
            return new DecryptedFields(cardNumber, expiry, cvc);
        }

        // Compound block: the card-number field holds all data
        log.debug("Detected compound encrypted block; parsing individual fields");
        String compoundPlaintext = vcnDecryptor.decrypt(parsed.encryptedCardNumber());
        return parseCompoundBlock(compoundPlaintext);
    }

    /**
     * Parse a pipe-delimited compound plaintext block into individual card
     * fields.
     *
     * <p>Expected format (from MockEmailProvider):
     * {@code card_number=4111-XXXX-XXXX-XXXX|expiry=MM/YY|cvv=NNN|...}</p>
     */
    private DecryptedFields parseCompoundBlock(String plaintext) {
        Map<String, String> fields = new HashMap<>();
        for (String part : plaintext.split("\\|")) {
            int eq = part.indexOf('=');
            if (eq > 0 && eq < part.length() - 1) {
                fields.put(
                        part.substring(0, eq).trim().toLowerCase(),
                        part.substring(eq + 1).trim());
            }
        }

        String cardNumber = fields.getOrDefault("card_number", null);
        String expiry = fields.getOrDefault("expiry", null);
        String cvc = fields.getOrDefault("cvv", fields.getOrDefault("cvc", null));

        if (cardNumber == null) {
            throw new VcnDecryptionException(
                    "Compound block did not contain a 'card_number' field");
        }

        log.debug("Compound block parsed: card={}, expiry present={}, cvc present={}",
                VcnDecryptor.mask(cardNumber), expiry != null, cvc != null);

        return new DecryptedFields(
                cardNumber,
                expiry != null ? expiry : "00/00",
                cvc != null ? cvc : "000"
        );
    }

    // ------------------------------------------------------------------
    // Validation helpers
    // ------------------------------------------------------------------

    /**
     * Validate the amount from the parsed data.  In the demo flow the
     * expected amount is the same as the parsed amount (self-validation).
     * In production this would look up the expected amount from a booking
     * or purchase-order system.
     */
    private boolean validateAmount(ParsedVcnData parsed) {
        if (parsed.amount() == null) {
            log.warn("Parsed data has no amount; skipping amount validation (treating as valid)");
            return true;
        }
        // Demo: compare against itself; a real implementation would fetch
        // the expected amount from an external source.
        BigDecimal expectedAmount = parsed.amount();
        return amountValidator.validate(expectedAmount, parsed.amount());
    }

    /**
     * Validate the supplier from the parsed data.  Uses the same
     * self-validation approach as {@link #validateAmount} for the demo.
     */
    private boolean validateSupplier(ParsedVcnData parsed) {
        if (parsed.supplier() == null) {
            log.warn("Parsed data has no supplier; skipping supplier validation (treating as valid)");
            return true;
        }
        // Demo: compare against itself; a real implementation would fetch
        // the expected supplier from an external source.
        String expectedSupplier = parsed.supplier();
        return supplierValidator.validate(expectedSupplier, parsed.supplier());
    }

    /**
     * Check whether the card expiry date is in the future.
     *
     * @param expiry the expiry date in {@code MM/yy} format
     * @return {@code true} if the card is not yet expired
     */
    private boolean checkExpiry(String expiry) {
        if (expiry == null || expiry.isBlank()) {
            log.warn("No expiry date available; treating as expired");
            return false;
        }

        try {
            YearMonth expiryMonth = YearMonth.parse(expiry, EXPIRY_FORMATTER);
            YearMonth currentMonth = YearMonth.now();
            boolean notExpired = !expiryMonth.isBefore(currentMonth);

            if (notExpired) {
                log.debug("Expiry check passed: expiry={}, current={}", expiryMonth, currentMonth);
            } else {
                log.warn("Expiry check FAILED: card expired (expiry={}, current={})",
                        expiryMonth, currentMonth);
            }
            return notExpired;
        } catch (DateTimeParseException e) {
            log.warn("Could not parse expiry date '{}'; treating as expired", expiry);
            return false;
        }
    }

    /**
     * Determine the overall {@link ValidationResult} from individual check
     * outcomes.  Returns {@link ValidationResult#VALID} only when every
     * check passes.
     */
    private ValidationResult determineOverallResult(boolean amountValid,
                                                     boolean supplierValid,
                                                     boolean notExpired) {
        if (!amountValid) {
            return ValidationResult.INVALID_AMOUNT;
        }
        if (!supplierValid) {
            return ValidationResult.INVALID_SUPPLIER;
        }
        if (!notExpired) {
            return ValidationResult.EXPIRED;
        }
        return ValidationResult.VALID;
    }

    /**
     * Build a payload representing a complete failure (e.g. decryption
     * error) where no card data is available.
     */
    private DecryptedVcnPayload buildFailedPayload(ParsedVcnData parsed,
                                                    ValidationResult result) {
        return new DecryptedVcnPayload(
                parsed.transactionRef(),
                null,   // cardNumber - not available
                null,   // expiry - not available
                null,   // cvc - not available
                parsed.issuer(),
                parsed.supplier(),
                parsed.amount(),
                false,
                false,
                false,
                result
        );
    }

    // ------------------------------------------------------------------
    // Internal record
    // ------------------------------------------------------------------

    /**
     * Holder for the three decrypted card fields.
     */
    private record DecryptedFields(
            String cardNumber,
            String expiry,
            String cvc
    ) {}
}
