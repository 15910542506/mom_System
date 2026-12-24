package com.mom.manufacturing.persistence.bom;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public record BomSubstituteCommand(long tenantId, long bomLineId, String substituteMaterialCode,
                                   int priorityNo, BigDecimal conversionRatio,
                                   LocalDate effectiveFrom, LocalDate effectiveTo) {
    public BomSubstituteCommand {
        if (tenantId <= 0 || bomLineId <= 0) throw new IllegalArgumentException("tenantId and bomLineId must be positive");
        substituteMaterialCode = requireText(substituteMaterialCode, "substituteMaterialCode");
        if (priorityNo <= 0) throw new IllegalArgumentException("priorityNo must be positive");
        Objects.requireNonNull(conversionRatio, "conversionRatio");
        if (conversionRatio.signum() <= 0) throw new IllegalArgumentException("conversionRatio must be positive");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        if (effectiveTo != null && effectiveTo.isBefore(effectiveFrom))
            throw new IllegalArgumentException("effectiveTo must not be before effectiveFrom");
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }
}
