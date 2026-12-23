package com.mom.license;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Objects;

/**
 * Offline Ed25519 license verifier. The issuer's private key must never be
 * present in this runtime module or in the customer deployment.
 */
public final class LicenseVerifier {
    private static final int SUPPORTED_SCHEMA = 1;
    private static final String SIGNATURE_ALGORITHM = "Ed25519";

    private final ObjectMapper objectMapper;
    private final java.security.PublicKey publicKey;
    private final Clock clock;
    private final String expectedProductCode;
    private final String expectedCustomerCode;
    private final int clientBuild;
    private final String machineFingerprint;

    public LicenseVerifier(
        ObjectMapper objectMapper,
        String publicKeyX509Base64,
        Clock clock,
        String expectedProductCode,
        String expectedCustomerCode,
        int clientBuild,
        String machineFingerprint
    ) {
        this.objectMapper = Objects.requireNonNull(objectMapper);
        this.objectMapper.registerModule(new JavaTimeModule());
        this.clock = Objects.requireNonNull(clock);
        this.expectedProductCode = requireText(expectedProductCode, "expectedProductCode");
        this.expectedCustomerCode = requireText(expectedCustomerCode, "expectedCustomerCode");
        this.clientBuild = clientBuild;
        this.machineFingerprint = machineFingerprint;
        try {
            byte[] encoded = Base64.getDecoder().decode(publicKeyX509Base64);
            this.publicKey = KeyFactory.getInstance(SIGNATURE_ALGORITHM)
                .generatePublic(new X509EncodedKeySpec(encoded));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid Ed25519 X.509 public key", ex);
        }
    }

    public LicenseClaims verify(LicenseEnvelope envelope) {
        if (envelope == null || isBlank(envelope.payload()) || isBlank(envelope.signature())) {
            throw failure(LicenseValidationException.Reason.MALFORMED, "License envelope is incomplete");
        }

        final byte[] payloadBytes;
        final byte[] signatureBytes;
        final LicenseClaims claims;
        try {
            payloadBytes = Base64.getDecoder().decode(envelope.payload());
            signatureBytes = Base64.getDecoder().decode(envelope.signature());
            Signature verifier = Signature.getInstance(SIGNATURE_ALGORITHM);
            verifier.initVerify(publicKey);
            verifier.update(payloadBytes);
            if (!verifier.verify(signatureBytes)) {
                throw failure(LicenseValidationException.Reason.BAD_SIGNATURE, "License signature is invalid");
            }
            claims = objectMapper.readValue(payloadBytes, LicenseClaims.class);
        } catch (LicenseValidationException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LicenseValidationException(
                LicenseValidationException.Reason.MALFORMED, "License payload cannot be decoded", ex);
        }

        validateClaims(claims);
        return claims;
    }

    private void validateClaims(LicenseClaims c) {
        if (c == null || c.schemaVersion() != SUPPORTED_SCHEMA) {
            throw failure(LicenseValidationException.Reason.UNSUPPORTED_SCHEMA, "Unsupported license schema");
        }
        if (isBlank(c.licenseNo()) || isBlank(c.customerCode()) || isBlank(c.productCode())
            || c.issuedAt() == null || c.notBefore() == null || c.expiresAt() == null
            || c.modules() == null || c.modules().isEmpty()
            || c.maxUsers() < 1 || c.maxFactories() < 1 || c.maxDevices() < 0
            || c.minClientBuild() < 1 || c.maxClientBuild() < c.minClientBuild()) {
            throw failure(LicenseValidationException.Reason.INVALID_CLAIMS, "License claims are incomplete or invalid");
        }
        if (!expectedProductCode.equals(c.productCode())) {
            throw failure(LicenseValidationException.Reason.WRONG_PRODUCT, "License is for another product");
        }
        if (!expectedCustomerCode.equals(c.customerCode())) {
            throw failure(LicenseValidationException.Reason.WRONG_CUSTOMER, "License is for another customer");
        }
        if (c.issuedAt().isAfter(c.notBefore()) || !c.expiresAt().isAfter(c.notBefore())) {
            throw failure(LicenseValidationException.Reason.INVALID_CLAIMS, "License validity interval is invalid");
        }

        Instant now = clock.instant();
        if (now.isBefore(c.notBefore())) {
            throw failure(LicenseValidationException.Reason.NOT_YET_VALID, "License is not active yet");
        }
        if (!now.isBefore(c.expiresAt())) {
            throw failure(LicenseValidationException.Reason.EXPIRED, "License has expired");
        }
        if (clientBuild < c.minClientBuild() || clientBuild > c.maxClientBuild()) {
            throw failure(LicenseValidationException.Reason.CLIENT_BUILD_NOT_ALLOWED, "Client build is outside license range");
        }
        if (c.machineFingerprint() != null && !c.machineFingerprint().isBlank()
            && !Objects.equals(c.machineFingerprint(), machineFingerprint)) {
            throw failure(LicenseValidationException.Reason.MACHINE_MISMATCH, "Machine fingerprint does not match");
        }
    }

    private static String requireText(String value, String name) {
        if (isBlank(value)) throw new IllegalArgumentException(name + " must not be blank");
        return value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static LicenseValidationException failure(LicenseValidationException.Reason reason, String message) {
        return new LicenseValidationException(reason, message);
    }
}
