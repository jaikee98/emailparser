package com.vcnparser.decrypt.crypto;

import com.vcnparser.common.exception.VcnDecryptionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Decrypts "encrypted" VCN field values.
 *
 * In the demo environment the MockEmailProvider encodes sensitive values as
 * {@code ENC[<base64-data>]}.  This component strips the envelope and
 * Base64-decodes the payload to recover the plaintext.
 *
 * <p><b>Security note:</b> The decrypted value is never written to logs in
 * full.  Only a masked representation (e.g. {@code ****1234}) is logged.</p>
 */
@Component
public class VcnDecryptor {

    private static final Logger log = LoggerFactory.getLogger(VcnDecryptor.class);

    private static final String ENC_PREFIX = "ENC[";
    private static final String ENC_SUFFIX = "]";

    /**
     * Decrypt a single field value that was encoded with the {@code ENC[...]}
     * envelope used by the mock email provider.
     *
     * @param encryptedValue the envelope-wrapped, Base64-encoded value
     * @return the decoded plaintext
     * @throws VcnDecryptionException if the value cannot be decoded
     */
    public String decrypt(String encryptedValue) {
        if (encryptedValue == null || encryptedValue.isBlank()) {
            throw new VcnDecryptionException("Encrypted value is null or blank");
        }

        try {
            String base64Data = stripEnvelope(encryptedValue);
            byte[] decoded = Base64.getDecoder().decode(base64Data);
            String plaintext = new String(decoded, StandardCharsets.UTF_8);

            log.debug("Successfully decrypted value (masked: {})", mask(plaintext));
            return plaintext;
        } catch (VcnDecryptionException e) {
            throw e;
        } catch (IllegalArgumentException e) {
            throw new VcnDecryptionException(
                    "Failed to Base64-decode encrypted value", e);
        } catch (Exception e) {
            throw new VcnDecryptionException(
                    "Unexpected error during decryption", e);
        }
    }

    /**
     * Strip the {@code ENC[...]} envelope.  If the value does not have the
     * envelope it is treated as raw Base64 for flexibility.
     */
    private String stripEnvelope(String value) {
        String trimmed = value.trim();
        if (trimmed.startsWith(ENC_PREFIX) && trimmed.endsWith(ENC_SUFFIX)) {
            return trimmed.substring(ENC_PREFIX.length(), trimmed.length() - ENC_SUFFIX.length());
        }
        log.warn("Value does not have ENC[...] envelope; treating as raw Base64");
        return trimmed;
    }

    /**
     * Return a masked version of a plaintext value suitable for logging.
     * Shows only the last four characters, e.g. {@code ****1234}.
     */
    public static String mask(String value) {
        if (value == null || value.length() <= 4) {
            return "****";
        }
        return "****" + value.substring(value.length() - 4);
    }
}
