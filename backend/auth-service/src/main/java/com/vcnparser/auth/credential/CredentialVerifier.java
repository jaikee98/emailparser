package com.vcnparser.auth.credential;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class CredentialVerifier {

    private static final Logger log = LoggerFactory.getLogger(CredentialVerifier.class);

    /**
     * Verifies the credentials for a given transaction reference and issuer.
     * In demo mode this always returns {@code true} to simulate successful
     * credential verification.
     *
     * @param transactionRef the transaction reference to verify
     * @param issuer         the card issuer
     * @return {@code true} if the credentials are valid
     */
    public boolean verifyCredentials(String transactionRef, String issuer) {
        log.info("Verifying credentials for transactionRef={}, issuer={}", transactionRef, issuer);
        // Demo stub: always succeeds
        boolean verified = true;
        log.info("Credential verification result: {}", verified ? "PASSED" : "FAILED");
        return verified;
    }
}
