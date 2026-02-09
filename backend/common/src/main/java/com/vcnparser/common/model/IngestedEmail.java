package com.vcnparser.common.model;

import java.time.Instant;
import java.util.List;

public record IngestedEmail(
    String messageId,
    String from,
    String subject,
    Instant receivedAt,
    String bodyText,
    String bodyHtml,
    List<EmailAttachment> attachments
) {
    public record EmailAttachment(
        String filename,
        String mimeType,
        byte[] content
    ) {}
}
