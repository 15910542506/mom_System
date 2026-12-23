package com.mom.license;

import java.time.Instant;
import java.util.Set;

/**
 * Claims covered by the Ed25519 signature. The JSON field names are part of the
 * signed wire format; changing them requires a schemaVersion increment.
 */
public record LicenseClaims(
    int schemaVersion,
    String licenseNo,
    String customerCode,
    String productCode,
    Instant issuedAt,
    Instant notBefore,
    Instant expiresAt,
    Set<String> modules,
    int maxUsers,
    int maxFactories,
    int maxDevices,
    int minClientBuild,
    int maxClientBuild,
    String machineFingerprint
) {
}
