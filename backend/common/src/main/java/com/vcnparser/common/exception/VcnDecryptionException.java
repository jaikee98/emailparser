package com.vcnparser.common.exception;

public class VcnDecryptionException extends RuntimeException {

    public VcnDecryptionException(String message) {
        super(message);
    }

    public VcnDecryptionException(String message, Throwable cause) {
        super(message, cause);
    }
}
