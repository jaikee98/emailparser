package com.vcnparser.auth.otp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class OtpGenerator {

    private static final Logger log = LoggerFactory.getLogger(OtpGenerator.class);
    private static final int OTP_LENGTH = 6;

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Generates a 6-digit OTP string, zero-padded if necessary.
     *
     * @return a 6-digit OTP
     */
    public String generateOtp() {
        int otp = secureRandom.nextInt((int) Math.pow(10, OTP_LENGTH));
        String otpString = String.format("%06d", otp);

        String masked = otpString.substring(0, 2) + "****";
        log.info("OTP generated: {}", masked);

        return otpString;
    }

    /**
     * Verifies that the provided OTP matches the expected OTP.
     * In demo mode this is called with the same value that was just generated,
     * so it will always succeed.
     *
     * @param otp         the OTP to verify
     * @param expectedOtp the expected OTP value
     * @return {@code true} if the OTPs match, {@code false} otherwise
     */
    public boolean verifyOtp(String otp, String expectedOtp) {
        boolean matches = otp != null && otp.equals(expectedOtp);
        log.info("OTP verification result: {}", matches ? "SUCCESS" : "FAILURE");
        return matches;
    }
}
