package com.mom.manufacturing.bom;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public record BomSubstitute(String tenantId, String parentMaterialCode, String componentMaterialCode,
                            String substituteMaterialCode, int priority, BigDecimal conversionRatio,
                            LocalDate effectiveFrom, LocalDate effectiveTo, Status status) {
    public enum Status { DRAFT, RELEASED, OBSOLETE }

    public BomSubstitute {
        tenantId = requireText(tenantId, "tenantId");
        parentMaterialCode = requireText(parentMaterialCode, "parentMaterialCode");
        componentMaterialCode = requireText(componentMaterialCode, "componentMaterialCode");
        substituteMaterialCode = requireText(substituteMaterialCode, "substituteMaterialCode");
        if (componentMaterialCode.equals(substituteMaterialCode))
            throw new IllegalArgumentException("A component cannot substitute itself");
        if (priority < 1) throw new IllegalArgumentException("priority must be positive; lower values win");
        Objects.requireNonNull(conversionRatio, "conversionRatio");
        if (conversionRatio.signum() <= 0) throw new IllegalArgumentException("conversionRatio must be positive");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        Objects.requireNonNull(status, "status");
        if (effectiveTo != null && effectiveTo.isBefore(effectiveFrom))
            throw new IllegalArgumentException("effectiveTo must not be before effectiveFrom");
    }

    public boolean effectiveOn(LocalDate date) {
        return status == Status.RELEASED && !date.isBefore(effectiveFrom)
            && (effectiveTo == null || !date.isAfter(effectiveTo));
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }
}
