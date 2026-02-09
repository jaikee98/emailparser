package com.vcnparser.parsing.strategy;

import com.vcnparser.common.model.IngestedEmail;
import com.vcnparser.common.model.IngestedEmail.EmailAttachment;
import com.vcnparser.common.model.ParsedVcnData;
import com.vcnparser.parsing.extractor.VcnPatternExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Strategy that parses VCN data from CSV attachments.
 * Looks for columns named "Card Number", "Expiry", "CVC", "Transaction Ref",
 * "Supplier", "Amount", etc. and extracts the first data row.
 */
@Component
@Order(3)
public class CsvAttachmentParser implements ParserStrategy {

    private static final Logger log = LoggerFactory.getLogger(CsvAttachmentParser.class);
    private static final String STRATEGY_NAME = "CsvAttachmentParser";
    private static final String CSV_MIME_TYPE = "text/csv";

    private final VcnPatternExtractor extractor;

    public CsvAttachmentParser(VcnPatternExtractor extractor) {
        this.extractor = extractor;
    }

    @Override
    public boolean supports(IngestedEmail email) {
        if (email == null || email.attachments() == null) {
            return false;
        }
        return email.attachments().stream()
                .anyMatch(att -> CSV_MIME_TYPE.equalsIgnoreCase(att.mimeType()));
    }

    @Override
    public Optional<ParsedVcnData> parse(IngestedEmail email) {
        log.info("[{}] Attempting to parse CSV attachments for messageId={}", STRATEGY_NAME, email.messageId());

        for (EmailAttachment attachment : email.attachments()) {
            if (!CSV_MIME_TYPE.equalsIgnoreCase(attachment.mimeType())) {
                continue;
            }

            log.debug("[{}] Processing CSV attachment: {}", STRATEGY_NAME, attachment.filename());

            Optional<ParsedVcnData> result = parseCsvAttachment(attachment, email);
            if (result.isPresent()) {
                log.info("[{}] Successfully parsed VCN data from CSV: {}", STRATEGY_NAME, attachment.filename());
                return result;
            }
        }

        log.warn("[{}] No VCN data found in any CSV attachment for messageId={}", STRATEGY_NAME, email.messageId());
        return Optional.empty();
    }

    @Override
    public String getStrategyName() {
        return STRATEGY_NAME;
    }

    /**
     * Parse a single CSV attachment and attempt to extract VCN data.
     * Expects a header row followed by at least one data row.
     */
    private Optional<ParsedVcnData> parseCsvAttachment(EmailAttachment attachment, IngestedEmail email) {
        if (attachment.content() == null || attachment.content().length == 0) {
            return Optional.empty();
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(attachment.content()), StandardCharsets.UTF_8))) {

            // Read header row
            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                log.warn("[{}] CSV file is empty: {}", STRATEGY_NAME, attachment.filename());
                return Optional.empty();
            }

            String[] headers = splitCsvLine(headerLine);
            Map<String, Integer> columnIndex = buildColumnIndex(headers);

            log.debug("[{}] CSV columns found: {}", STRATEGY_NAME, Arrays.toString(headers));

            // Read and process data rows; use the first row that yields a valid result
            String dataLine;
            while ((dataLine = reader.readLine()) != null) {
                if (dataLine.isBlank()) {
                    continue;
                }

                String[] values = splitCsvLine(dataLine);
                Optional<ParsedVcnData> result = extractFromRow(columnIndex, values, email);
                if (result.isPresent()) {
                    return result;
                }
            }
        } catch (IOException e) {
            log.error("[{}] Failed to read CSV attachment: {}", STRATEGY_NAME, attachment.filename(), e);
        }

        return Optional.empty();
    }

    /**
     * Build a case-insensitive mapping from normalised column names to their indices.
     */
    private Map<String, Integer> buildColumnIndex(String[] headers) {
        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < headers.length; i++) {
            String normalised = normaliseColumnName(headers[i]);
            index.put(normalised, i);
        }
        return index;
    }

    /**
     * Extract VCN data from a single CSV data row using column positions.
     * Falls back to the regex-based VcnPatternExtractor for cell-level extraction.
     */
    private Optional<ParsedVcnData> extractFromRow(Map<String, Integer> columnIndex,
                                                     String[] values,
                                                     IngestedEmail email) {
        String cardNumber = getCellValue(columnIndex, values, "cardnumber", "card_number", "card");
        String expiry = getCellValue(columnIndex, values, "expiry", "expirydate", "expiration", "expiration_date");
        String cvc = getCellValue(columnIndex, values, "cvc", "cvv", "securitycode", "security_code");
        String transactionRef = getCellValue(columnIndex, values, "transactionref", "transaction_ref",
                "txnref", "txn_ref", "reference", "ref");
        String supplier = getCellValue(columnIndex, values, "supplier", "vendor", "merchant");
        String issuer = getCellValue(columnIndex, values, "issuer", "cardholder", "card_holder");
        String amountStr = getCellValue(columnIndex, values, "amount", "total", "value");

        // Use the extractor to validate/normalise values from cells where needed
        Optional<String> txnRef = transactionRef != null
                ? extractor.extractTransactionRef(transactionRef).or(() -> Optional.of(transactionRef))
                : Optional.empty();
        Optional<String> encCard = cardNumber != null ? Optional.of(cardNumber) : Optional.empty();
        Optional<String> encExpiry = expiry != null ? Optional.of(expiry) : Optional.empty();
        Optional<String> encCvc = cvc != null ? Optional.of(cvc) : Optional.empty();

        if (txnRef.isEmpty() || encCard.isEmpty() || encExpiry.isEmpty() || encCvc.isEmpty()) {
            log.debug("[{}] Missing required fields in CSV row - txnRef={}, card={}, expiry={}, cvc={}",
                    STRATEGY_NAME,
                    txnRef.isPresent(),
                    encCard.isPresent(),
                    encExpiry.isPresent(),
                    encCvc.isPresent());
            return Optional.empty();
        }

        BigDecimal amount = null;
        if (amountStr != null) {
            // Try extracting with the pattern extractor first (handles $X,XXX.XX format)
            amount = extractor.extractAmount(amountStr)
                    .orElseGet(() -> {
                        try {
                            return new BigDecimal(amountStr.replace(",", "").trim());
                        } catch (NumberFormatException e) {
                            log.warn("[{}] Could not parse amount value: {}", STRATEGY_NAME, amountStr);
                            return null;
                        }
                    });
        }

        ParsedVcnData data = new ParsedVcnData(
                txnRef.get(),
                encCard.get(),
                encExpiry.get(),
                encCvc.get(),
                issuer,
                supplier,
                amount,
                email.receivedAt()
        );

        return Optional.of(data);
    }

    /**
     * Look up a cell value by trying multiple possible column name variants.
     * Returns the trimmed cell value, or null if no matching column is found
     * or the cell is empty.
     */
    private String getCellValue(Map<String, Integer> columnIndex, String[] values, String... nameVariants) {
        for (String name : nameVariants) {
            Integer idx = columnIndex.get(name);
            if (idx != null && idx < values.length) {
                String value = values[idx].trim();
                if (!value.isEmpty()) {
                    return value;
                }
            }
        }
        return null;
    }

    /**
     * Normalise a column header name: trim, lowercase, remove spaces and special characters.
     */
    private String normaliseColumnName(String header) {
        return header.trim().toLowerCase().replaceAll("[\\s\\-]+", "_").replaceAll("[^a-z0-9_]", "");
    }

    /**
     * Split a CSV line by comma, handling basic quoting.
     */
    private String[] splitCsvLine(String line) {
        // Simple CSV split: handles double-quoted fields containing commas
        java.util.List<String> fields = new java.util.ArrayList<>();
        boolean inQuotes = false;
        StringBuilder current = new StringBuilder();

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString().trim());

        return fields.toArray(new String[0]);
    }
}
