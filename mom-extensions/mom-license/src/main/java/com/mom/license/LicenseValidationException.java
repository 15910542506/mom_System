package com.mom.license;

public final class LicenseValidationException extends RuntimeException {
    public enum Reason {
        MALFORMED, BAD_SIGNATURE, UNSUPPORTED_SCHEMA, WRONG_PRODUCT, WRONG_CUSTOMER,
        NOT_YET_VALID, EXPIRED, CLIENT_BUILD_NOT_ALLOWED, MACHINE_MISMATCH,
        INVALID_CLAIMS
    }

    private final Reason reason;

    public LicenseValidationException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public LicenseValidationException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
