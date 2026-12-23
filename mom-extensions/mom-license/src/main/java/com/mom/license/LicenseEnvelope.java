package com.mom.license;

/**
 * Envelope contains Base64 of the exact UTF-8 JSON payload bytes and the
 * Base64 Ed25519 signature over those bytes. The payload is never re-serialized
 * before signature verification.
 */
public record LicenseEnvelope(String payload, String signature) {
}
