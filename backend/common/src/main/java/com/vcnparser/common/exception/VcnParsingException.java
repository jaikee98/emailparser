package com.vcnparser.common.exception;

public class VcnParsingException extends RuntimeException {

    public VcnParsingException(String message) {
        super(message);
    }

    public VcnParsingException(String message, Throwable cause) {
        super(message, cause);
    }
}
