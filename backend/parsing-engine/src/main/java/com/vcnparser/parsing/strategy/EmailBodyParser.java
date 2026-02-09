package com.vcnparser.parsing.strategy;

import com.vcnparser.common.model.IngestedEmail;
import com.vcnparser.common.model.ParsedVcnData;
import com.vcnparser.parsing.extractor.VcnPatternExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Strategy that parses VCN data from the email body (plain text or HTML).
 * This is the highest-priority strategy since most VCN emails embed
 * card details directly in the message body.
 */
@Component
@Order(1)
public class EmailBodyParser implements ParserStrategy {

    private static final Logger log = LoggerFactory.getLogger(EmailBodyParser.class);
    private static final String STRATEGY_NAME = "EmailBodyParser";

    // Simple regex to strip HTML tags for fallback HTML parsing
    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]+>");

    private final VcnPatternExtractor extractor;

    public EmailBodyParser(VcnPatternExtractor extractor) {
        this.extractor = extractor;
    }

    @Override
    public boolean supports(IngestedEmail email) {
        if (email == null) {
            return false;
        }
        boolean hasText = email.bodyText() != null && !email.bodyText().isBlank();
        boolean hasHtml = email.bodyHtml() != null && !email.bodyHtml().isBlank();
        return hasText || hasHtml;
    }

    @Override
    public Optional<ParsedVcnData> parse(IngestedEmail email) {
        log.info("[{}] Attempting to parse email body for messageId={}", STRATEGY_NAME, email.messageId());

        // Try plain text body first
        String text = email.bodyText();
        if (text != null && !text.isBlank()) {
            log.debug("[{}] Using bodyText for parsing", STRATEGY_NAME);
            Optional<ParsedVcnData> result = extractFromText(text, email);
            if (result.isPresent()) {
                return result;
            }
            log.debug("[{}] bodyText did not yield all required fields, falling back to bodyHtml", STRATEGY_NAME);
        }

        // Fallback to HTML body (strip tags first)
        String html = email.bodyHtml();
        if (html != null && !html.isBlank()) {
            log.debug("[{}] Stripping HTML tags and parsing bodyHtml", STRATEGY_NAME);
            String stripped = stripHtmlTags(html);
            return extractFromText(stripped, email);
        }

        log.warn("[{}] No parseable body content found for messageId={}", STRATEGY_NAME, email.messageId());
        return Optional.empty();
    }

    @Override
    public String getStrategyName() {
        return STRATEGY_NAME;
    }

    /**
     * Extract all VCN fields from the given plain text.
     * Returns a populated ParsedVcnData only if the required fields
     * (transactionRef, encryptedCardNumber, encryptedExpiry, encryptedCvc) are present.
     */
    private Optional<ParsedVcnData> extractFromText(String text, IngestedEmail email) {
        Optional<String> transactionRef = extractor.extractTransactionRef(text);
        Optional<String> cardNumber = extractor.extractEncryptedCardNumber(text);
        Optional<String> expiry = extractor.extractEncryptedExpiry(text);
        Optional<String> cvc = extractor.extractEncryptedCvc(text);

        if (transactionRef.isEmpty() || cardNumber.isEmpty()
                || expiry.isEmpty() || cvc.isEmpty()) {
            log.debug("[{}] Missing required fields - txnRef={}, card={}, expiry={}, cvc={}",
                    STRATEGY_NAME,
                    transactionRef.isPresent(),
                    cardNumber.isPresent(),
                    expiry.isPresent(),
                    cvc.isPresent());
            return Optional.empty();
        }

        // Extract optional fields
        Optional<String> supplier = extractor.extractSupplier(text);
        Optional<String> cardholder = extractor.extractCardholder(text);
        Optional<BigDecimal> amount = extractor.extractAmount(text);

        ParsedVcnData data = new ParsedVcnData(
                transactionRef.get(),
                cardNumber.get(),
                expiry.get(),
                cvc.get(),
                cardholder.orElse(null),       // issuer field holds cardholder/issuer info
                supplier.orElse(null),
                amount.orElse(null),
                email.receivedAt()
        );

        log.info("[{}] Successfully parsed VCN data for transactionRef={}", STRATEGY_NAME, data.transactionRef());
        return Optional.of(data);
    }

    /**
     * Remove HTML tags from a string to produce plain text for pattern matching.
     */
    private String stripHtmlTags(String html) {
        // Replace <br>, <p>, <div> tags with newlines to preserve line structure
        String withNewlines = html
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</(p|div|tr|li)>", "\n")
                .replaceAll("(?i)</td>", "\t");
        return HTML_TAG_PATTERN.matcher(withNewlines).replaceAll("").trim();
    }
}
