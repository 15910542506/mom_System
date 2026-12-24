package com.mom.manufacturing.persistence.bom;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record BomRevisionDraftCommand(long tenantId, String bomCode, String parentMaterialCode,
                                      int revisionNo, LocalDate effectiveFrom, LocalDate effectiveTo,
                                      String changeReason, List<BomLineCommand> lines) {
    public BomRevisionDraftCommand {
        if (tenantId <= 0) throw new IllegalArgumentException("tenantId must be positive");
        bomCode = required(bomCode, "bomCode", 64);
        parentMaterialCode = required(parentMaterialCode, "parentMaterialCode", 64);
        if (revisionNo <= 0) throw new IllegalArgumentException("revisionNo must be positive");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        if (effectiveTo != null && effectiveTo.isBefore(effectiveFrom))
            throw new IllegalArgumentException("effectiveTo must not be before effectiveFrom");
        changeReason = changeReason == null ? null : changeReason.trim();
        if (changeReason != null && changeReason.length() > 500)
            throw new IllegalArgumentException("changeReason exceeds 500 characters");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
        if (lines.isEmpty()) throw new IllegalArgumentException("A BOM revision must contain at least one line");
        if (lines.stream().map(BomLineCommand::lineNo).distinct().count() != lines.size())
            throw new IllegalArgumentException("BOM line numbers must be unique");
    }

    private static String required(String value, String name, int max) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        String normalized = value.trim();
        if (normalized.length() > max) throw new IllegalArgumentException(name + " exceeds " + max + " characters");
        return normalized;
    }
}
