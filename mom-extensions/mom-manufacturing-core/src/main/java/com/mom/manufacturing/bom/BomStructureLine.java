package com.mom.manufacturing.bom;

import java.math.BigDecimal;
import java.util.Objects;

/** One parent-to-component relationship in a BOM snapshot. */
public record BomStructureLine(String parentMaterialCode, String componentMaterialCode,
                               BigDecimal quantityPerParent, String unit, BigDecimal scrapRate) {
    public BomStructureLine {
        parentMaterialCode = requireText(parentMaterialCode, "parentMaterialCode");
        componentMaterialCode = requireText(componentMaterialCode, "componentMaterialCode");
        unit = requireText(unit, "unit");
        Objects.requireNonNull(quantityPerParent, "quantityPerParent");
        Objects.requireNonNull(scrapRate, "scrapRate");
        if (quantityPerParent.signum() <= 0) throw new IllegalArgumentException("quantityPerParent must be positive");
        if (scrapRate.signum() < 0 || scrapRate.compareTo(BigDecimal.ONE) >= 0)
            throw new IllegalArgumentException("scrapRate must be in [0, 1)");
        if (parentMaterialCode.equals(componentMaterialCode))
            throw new IllegalArgumentException("A material cannot directly contain itself");
    }
    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }
}
