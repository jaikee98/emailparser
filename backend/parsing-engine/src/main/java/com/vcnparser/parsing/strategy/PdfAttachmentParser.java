package com.vcnparser.parsing.strategy;

import com.vcnparser.common.model.IngestedEmail;
import com.vcnparser.common.model.IngestedEmail.EmailAttachment;
import com.vcnparser.common.model.ParsedVcnData;
import com.vcnparser.parsing.extractor.VcnPatternExtractor;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.xml.sax.SAXException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Optional;

/**
 * Strategy that parses VCN data from PDF attachments using Apache Tika.
 * This strategy is tried after the email body parser.
 */
@Component
@Order(2)
public class PdfAttachmentParser implements ParserStrategy {

    private static final Logger log = LoggerFactory.getLogger(PdfAttachmentParser.class);
    private static final String STRATEGY_NAME = "PdfAttachmentParser";
    private static final String PDF_MIME_TYPE = "application/pdf";

    private final VcnPatternExtractor extractor;

    public PdfAttachmentParser(VcnPatternExtractor extractor) {
        this.extractor = extractor;
    }

    @Override
    public boolean supports(IngestedEmail email) {
        if (email == null || email.attachments() == null) {
            return false;
        }
        return email.attachments().stream()
                .anyMatch(att -> PDF_MIME_TYPE.equalsIgnoreCase(att.mimeType()));
    }

    @Override
    public Optional<ParsedVcnData> parse(IngestedEmail email) {
        log.info("[{}] Attempting to parse PDF attachments for messageId={}", STRATEGY_NAME, email.messageId());

        for (EmailAttachment attachment : email.attachments()) {
            if (!PDF_MIME_TYPE.equalsIgnoreCase(attachment.mimeType())) {
                continue;
            }

            log.debug("[{}] Processing PDF attachment: {}", STRATEGY_NAME, attachment.filename());

            Optional<String> extractedText = extractTextFromPdf(attachment);
            if (extractedText.isEmpty()) {
                log.warn("[{}] Could not extract text from PDF: {}", STRATEGY_NAME, attachment.filename());
                continue;
            }

            String text = extractedText.get();
            Optional<ParsedVcnData> result = extractVcnData(text, email);
            if (result.isPresent()) {
                log.info("[{}] Successfully parsed VCN data from PDF: {}", STRATEGY_NAME, attachment.filename());
                return result;
            }
        }

        log.warn("[{}] No VCN data found in any PDF attachment for messageId={}", STRATEGY_NAME, email.messageId());
        return Optional.empty();
    }

    @Override
    public String getStrategyName() {
        return STRATEGY_NAME;
    }

    /**
     * Extract plain text from a PDF attachment using Apache Tika.
     */
    private Optional<String> extractTextFromPdf(EmailAttachment attachment) {
        if (attachment.content() == null || attachment.content().length == 0) {
            return Optional.empty();
        }

        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(attachment.content())) {
            BodyContentHandler handler = new BodyContentHandler(-1); // no write limit
            Metadata metadata = new Metadata();
            AutoDetectParser parser = new AutoDetectParser();
            ParseContext context = new ParseContext();

            parser.parse(inputStream, handler, metadata, context);

            String text = handler.toString();
            if (text != null && !text.isBlank()) {
                log.debug("[{}] Extracted {} characters from PDF: {}",
                        STRATEGY_NAME, text.length(), attachment.filename());
                return Optional.of(text);
            }
        } catch (IOException | SAXException | TikaException e) {
            log.error("[{}] Failed to extract text from PDF: {}", STRATEGY_NAME, attachment.filename(), e);
        }

        return Optional.empty();
    }

    /**
     * Extract VCN data from the text content of a PDF using the pattern extractor.
     * Returns a populated ParsedVcnData only if all required fields are found.
     */
    private Optional<ParsedVcnData> extractVcnData(String text, IngestedEmail email) {
        Optional<String> transactionRef = extractor.extractTransactionRef(text);
        Optional<String> cardNumber = extractor.extractEncryptedCardNumber(text);
        Optional<String> expiry = extractor.extractEncryptedExpiry(text);
        Optional<String> cvc = extractor.extractEncryptedCvc(text);

        if (transactionRef.isEmpty() || cardNumber.isEmpty()
                || expiry.isEmpty() || cvc.isEmpty()) {
            log.debug("[{}] Missing required fields in PDF text - txnRef={}, card={}, expiry={}, cvc={}",
                    STRATEGY_NAME,
                    transactionRef.isPresent(),
                    cardNumber.isPresent(),
                    expiry.isPresent(),
                    cvc.isPresent());
            return Optional.empty();
        }

        Optional<String> supplier = extractor.extractSupplier(text);
        Optional<String> cardholder = extractor.extractCardholder(text);
        Optional<BigDecimal> amount = extractor.extractAmount(text);

        ParsedVcnData data = new ParsedVcnData(
                transactionRef.get(),
                cardNumber.get(),
                expiry.get(),
                cvc.get(),
                cardholder.orElse(null),
                supplier.orElse(null),
                amount.orElse(null),
                email.receivedAt()
        );

        return Optional.of(data);
    }
}
