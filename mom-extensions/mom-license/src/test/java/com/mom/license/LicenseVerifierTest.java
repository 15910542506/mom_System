package com.mom.license;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class LicenseVerifierTest {
    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");

    @Test
    void acceptsValidSignedLicense() throws Exception {
        KeyPair pair = keyPair();
        byte[] payload = payloadJson();
        LicenseClaims claims = verifier(pair).verify(envelope(pair, payload));
        assertEquals("MOM-TEST-001", claims.licenseNo());
        assertEquals(3, claims.maxFactories());
    }

    @Test
    void rejectsTamperedPayload() throws Exception {
        KeyPair pair = keyPair();
        byte[] payload = payloadJson();
        LicenseEnvelope valid = envelope(pair, payload);
        byte[] tampered = new String(payload, StandardCharsets.UTF_8)
            .replace("MOM-TEST-001", "MOM-TEST-999").getBytes(StandardCharsets.UTF_8);
        LicenseEnvelope altered = new LicenseEnvelope(
            Base64.getEncoder().encodeToString(tampered), valid.signature());
        LicenseValidationException ex = assertThrows(
            LicenseValidationException.class, () -> verifier(pair).verify(altered));
        assertEquals(LicenseValidationException.Reason.BAD_SIGNATURE, ex.reason());
    }

    @Test
    void rejectsExpiredLicense() throws Exception {
        KeyPair pair = keyPair();
        byte[] payload = new String(payloadJson(), StandardCharsets.UTF_8)
            .replace("2027-12-23T12:00:00Z", "2026-12-23T11:59:59Z")
            .getBytes(StandardCharsets.UTF_8);
        LicenseValidationException ex = assertThrows(
            LicenseValidationException.class, () -> verifier(pair).verify(envelope(pair, payload)));
        assertEquals(LicenseValidationException.Reason.EXPIRED, ex.reason());
    }

    private static LicenseVerifier verifier(KeyPair pair) {
        return new LicenseVerifier(
            new ObjectMapper(),
            Base64.getEncoder().encodeToString(pair.getPublic().getEncoded()),
            Clock.fixed(NOW, ZoneOffset.UTC),
            "MOM-PLATFORM",
            "CUSTOMER-DEMO",
            100,
            null
        );
    }

    private static KeyPair keyPair() throws Exception {
        return KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
    }

    private static LicenseEnvelope envelope(KeyPair pair, byte[] payload) throws Exception {
        Signature signer = Signature.getInstance("Ed25519");
        signer.initSign(pair.getPrivate());
        signer.update(payload);
        return new LicenseEnvelope(
            Base64.getEncoder().encodeToString(payload),
            Base64.getEncoder().encodeToString(signer.sign())
        );
    }

    private static byte[] payloadJson() {
        return """
            {
              "schemaVersion": 1,
              "licenseNo": "MOM-TEST-001",
              "customerCode": "CUSTOMER-DEMO",
              "productCode": "MOM-PLATFORM",
              "issuedAt": "2026-12-22T12:00:00Z",
              "notBefore": "2026-12-23T00:00:00Z",
              "expiresAt": "2027-12-23T12:00:00Z",
              "modules": ["PLATFORM", "MDM", "EXECUTION"],
              "maxUsers": 100,
              "maxFactories": 3,
              "maxDevices": 500,
              "minClientBuild": 1,
              "maxClientBuild": 9999,
              "machineFingerprint": null
            }
            """.getBytes(StandardCharsets.UTF_8);
    }
}
