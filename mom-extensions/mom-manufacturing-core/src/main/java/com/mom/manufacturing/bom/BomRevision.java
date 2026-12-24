package com.mom.manufacturing.bom;

import java.time.LocalDate;
import java.util.Objects;

public record BomRevision(String tenantId, String materialCode, String revision,
                          LocalDate effectiveFrom, LocalDate effectiveTo, Status status) {
    public enum Status { DRAFT, RELEASED, OBSOLETE }
    public BomRevision {
        tenantId = requireText(tenantId, "tenantId");
        materialCode = requireText(materialCode, "materialCode");
        revision = requireText(revision, "revision");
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
