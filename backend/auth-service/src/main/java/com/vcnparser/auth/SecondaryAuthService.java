package com.vcnparser.auth;

import com.vcnparser.auth.credential.CredentialVerifier;
import com.vcnparser.auth.otp.OtpGenerator;
import com.vcnparser.common.event.AuthCompletedEvent;
import com.vcnparser.common.event.VcnDecryptedEvent;
import com.vcnparser.common.model.DecryptedVcnPayload;
import com.vcnparser.common.model.ValidationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Service
public class SecondaryAuthService {

    private static final Logger log = LoggerFactory.getLogger(SecondaryAuthService.class);

    private final OtpGenerator otpGenerator;
    private final CredentialVerifier credentialVerifier;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${vcn.auth.otp-required:false}")
    private boolean otpRequired;

    public SecondaryAuthService(OtpGenerator otpGenerator,
                                CredentialVerifier credentialVerifier,
                                ApplicationEventPublisher eventPublisher) {
        this.otpGenerator = otpGenerator;
        this.credentialVerifier = credentialVerifier;
        this.eventPublisher = eventPublisher;
    }

    @EventListener
    public void onVcnDecrypted(VcnDecryptedEvent event) {
        String transactionId = event.getTransactionId();
        DecryptedVcnPayload payload = event.getPayload();

        log.info("Received VcnDecryptedEvent for transactionId={}", transactionId);

        // Check if the payload passed overall validation
        if (payload.overallResult() != ValidationResult.VALID) {
            log.warn("Payload validation failed for transactionId={}: result={}",
                    transactionId, payload.overallResult());
            publishResult(transactionId, payload, false);
            return;
        }

        log.info("Payload validation passed for transactionId={}, proceeding with secondary auth",
                transactionId);

        boolean authenticated = true;

        // OTP verification step (if configured)
        if (otpRequired) {
            log.info("OTP is required for transactionId={}, initiating OTP flow", transactionId);
            authenticated = performOtpVerification(transactionId);
        } else {
            log.info("OTP not required for transactionId={}, skipping OTP step", transactionId);
        }

        // Credential verification step
        if (authenticated) {
            boolean credentialsValid = credentialVerifier.verifyCredentials(
                    payload.transactionRef(), payload.issuer());
            if (!credentialsValid) {
                log.warn("Credential verification failed for transactionId={}", transactionId);
                authenticated = false;
            }
        }

        log.info("Secondary auth completed for transactionId={}: authenticated={}",
                transactionId, authenticated);
        publishResult(transactionId, payload, authenticated);
    }

    private boolean performOtpVerification(String transactionId) {
        String otp = otpGenerator.generateOtp();

        // Simulate a small delay for the OTP delivery/entry cycle
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("OTP verification interrupted for transactionId={}", transactionId);
            return false;
        }

        // In demo mode, auto-verify with the same OTP (simulates user entering the correct OTP)
        boolean otpValid = otpGenerator.verifyOtp(otp, otp);
        log.info("OTP verification for transactionId={}: {}", transactionId, otpValid ? "PASSED" : "FAILED");
        return otpValid;
    }

    private void publishResult(String transactionId, DecryptedVcnPayload payload, boolean authenticated) {
        AuthCompletedEvent authEvent = new AuthCompletedEvent(this, transactionId, payload, authenticated);
        eventPublisher.publishEvent(authEvent);
        log.info("Published AuthCompletedEvent for transactionId={}, authenticated={}",
                transactionId, authenticated);
    }
}
