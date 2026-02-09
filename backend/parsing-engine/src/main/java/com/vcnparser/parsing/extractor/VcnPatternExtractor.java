package com.vcnparser.parsing.extractor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility component that uses regex patterns to extract VCN-related fields
 * from plain text content (email bodies, extracted PDF text, etc.).
 */
@Component
public class VcnPatternExtractor {

    private static final Logger log = LoggerFactory.getLogger(VcnPatternExtractor.class);

    // Encrypted card number: ENC[...] appearing after a "Card Number" label
    private static final Pattern ENCRYPTED_CARD_NUMBER_PATTERN =
            Pattern.compile("(?i)card\\s*number\\s*[:=]?\\s*(ENC\\[[^]]+])");

    // Fallback: first ENC[...] block in text (used when no labelled card number found)
    private static final Pattern GENERIC_ENC_PATTERN =
            Pattern.compile("(ENC\\[[^]]+])");

    // Transaction reference: TXN-XXXXXXXX-XXXXX
    private static final Pattern TRANSACTION_REF_PATTERN =
            Pattern.compile("(TXN-\\d{8}-\\w+)");

    // Amount: $X,XXX.XX  (with optional comma grouping)
    private static final Pattern AMOUNT_PATTERN =
            Pattern.compile("\\$([\\d,]+\\.\\d{2})");

    // Cardholder / customer name after label
    private static final Pattern CARDHOLDER_PATTERN =
            Pattern.compile("(?i)cardholder\\s*[:=]?\\s*(.+?)(?:\\r?\\n|$)");

    // Supplier name after label
    private static final Pattern SUPPLIER_PATTERN =
            Pattern.compile("(?i)supplier\\s*[:=]?\\s*(.+?)(?:\\r?\\n|$)");

    // Encrypted expiry: ENC[...] appearing after an "Expiry" label
    private static final Pattern ENCRYPTED_EXPIRY_PATTERN =
            Pattern.compile("(?i)expir(?:y|ation)\\s*(?:date)?\\s*[:=]?\\s*(ENC\\[[^]]+])");

    // Encrypted CVC: ENC[...] appearing after a "CVC" / "CVV" label
    private static final Pattern ENCRYPTED_CVC_PATTERN =
            Pattern.compile("(?i)(?:cvc|cvv)\\s*[:=]?\\s*(ENC\\[[^]]+])");

    /**
     * Extract an encrypted card number from the text.
     * Looks for a labelled "Card Number: ENC[...]" first, then falls back to the
     * first ENC[...] token in the text.
     */
    public Optional<String> extractEncryptedCardNumber(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        Matcher labelled = ENCRYPTED_CARD_NUMBER_PATTERN.matcher(text);
        if (labelled.find()) {
            log.debug("Extracted labelled encrypted card number");
            return Optional.of(labelled.group(1));
        }
        // Fallback: grab the first ENC block that is NOT already claimed by expiry/cvc
        // To keep it simple, just return the first ENC block
        Matcher generic = GENERIC_ENC_PATTERN.matcher(text);
        if (generic.find()) {
            log.debug("Extracted generic ENC block as card number");
            return Optional.of(generic.group(1));
        }
        return Optional.empty();
    }

    /**
     * Extract a transaction reference matching TXN-XXXXXXXX-XXXXX.
     */
    public Optional<String> extractTransactionRef(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        Matcher m = TRANSACTION_REF_PATTERN.matcher(text);
        if (m.find()) {
            log.debug("Extracted transaction ref: {}", m.group(1));
            return Optional.of(m.group(1));
        }
        return Optional.empty();
    }

    /**
     * Extract a monetary amount in format $X,XXX.XX and return it as a BigDecimal.
     */
    public Optional<BigDecimal> extractAmount(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        Matcher m = AMOUNT_PATTERN.matcher(text);
        if (m.find()) {
            String raw = m.group(1).replace(",", "");
            try {
                BigDecimal amount = new BigDecimal(raw);
                log.debug("Extracted amount: {}", amount);
                return Optional.of(amount);
            } catch (NumberFormatException e) {
                log.warn("Failed to parse amount from: {}", m.group(1));
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    /**
     * Extract a cardholder / customer name appearing after "Cardholder:".
     */
    public Optional<String> extractCardholder(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        Matcher m = CARDHOLDER_PATTERN.matcher(text);
        if (m.find()) {
            String name = m.group(1).trim();
            log.debug("Extracted cardholder: {}", name);
            return name.isEmpty() ? Optional.empty() : Optional.of(name);
        }
        return Optional.empty();
    }

    /**
     * Extract a supplier name appearing after "Supplier:".
     */
    public Optional<String> extractSupplier(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        Matcher m = SUPPLIER_PATTERN.matcher(text);
        if (m.find()) {
            String name = m.group(1).trim();
            log.debug("Extracted supplier: {}", name);
            return name.isEmpty() ? Optional.empty() : Optional.of(name);
        }
        return Optional.empty();
    }

    /**
     * Extract an encrypted expiry date (ENC[...]) appearing after an "Expiry" label.
     */
    public Optional<String> extractEncryptedExpiry(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        Matcher m = ENCRYPTED_EXPIRY_PATTERN.matcher(text);
        if (m.find()) {
            log.debug("Extracted encrypted expiry");
            return Optional.of(m.group(1));
        }
        return Optional.empty();
    }

    /**
     * Extract an encrypted CVC (ENC[...]) appearing after a "CVC" or "CVV" label.
     */
    public Optional<String> extractEncryptedCvc(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        Matcher m = ENCRYPTED_CVC_PATTERN.matcher(text);
        if (m.find()) {
            log.debug("Extracted encrypted CVC");
            return Optional.of(m.group(1));
        }
        return Optional.empty();
    }
}
