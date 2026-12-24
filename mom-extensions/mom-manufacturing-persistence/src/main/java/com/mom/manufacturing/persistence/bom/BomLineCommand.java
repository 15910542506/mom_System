package com.mom.manufacturing.persistence.bom;

import java.math.BigDecimal;
import java.util.Objects;

public record BomLineCommand(int lineNo, String componentMaterialCode, BigDecimal requiredQuantity,
                             String unitCode, BigDecimal scrapRate, String issuePolicy) {
    public BomLineCommand {
        if (lineNo <= 0) throw new IllegalArgumentException("lineNo must be positive");
        componentMaterialCode = required(componentMaterialCode, "componentMaterialCode", 64);
        Objects.requireNonNull(requiredQuantity, "requiredQuantity");
        if (requiredQuantity.signum() <= 0 || requiredQuantity.scale() > 6)
            throw new IllegalArgumentException("requiredQuantity must be positive with at most 6 decimal places");
        unitCode = required(unitCode, "unitCode", 16);
        Objects.requireNonNull(scrapRate, "scrapRate");
        if (scrapRate.signum() < 0 || scrapRate.compareTo(BigDecimal.ONE) >= 0 || scrapRate.scale() > 6)
            throw new IllegalArgumentException("scrapRate must be in [0, 1) with at most 6 decimal places");
        issuePolicy = required(issuePolicy, "issuePolicy", 20);
        if (!"PICK".equals(issuePolicy) && !"BACKFLUSH".equals(issuePolicy))
            throw new IllegalArgumentException("issuePolicy must be PICK or BACKFLUSH");
    }

    private static String required(String value, String name, int max) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        String normalized = value.trim();
        if (normalized.length() > max) throw new IllegalArgumentException(name + " exceeds " + max + " characters");
        return normalized;
    }
}
