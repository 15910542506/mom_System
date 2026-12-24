package com.mom.manufacturing.bom;

import java.math.BigDecimal;
import java.util.Objects;

public record BomLine(String materialCode, BigDecimal quantity, String unit, BigDecimal scrapRate) {
    public BomLine {
        materialCode = requireText(materialCode, "materialCode");
        unit = requireText(unit, "unit");
        Objects.requireNonNull(quantity, "quantity");
        Objects.requireNonNull(scrapRate, "scrapRate");
        if (quantity.signum() <= 0) throw new IllegalArgumentException("quantity must be positive");
        if (scrapRate.signum() < 0 || scrapRate.compareTo(BigDecimal.ONE) >= 0)
            throw new IllegalArgumentException("scrapRate must be in [0, 1)");
    }
    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }
}
