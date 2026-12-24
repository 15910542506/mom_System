package com.mom.manufacturing.bom;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Deterministic single-level BOM explosion; quantities are rounded upward to requested precision. */
public final class BomCalculator {
    public List<BomRequirement> calculate(Collection<BomLine> lines, BigDecimal productionQuantity, int scale) {
        Objects.requireNonNull(lines, "lines");
        Objects.requireNonNull(productionQuantity, "productionQuantity");
        if (productionQuantity.signum() <= 0) throw new IllegalArgumentException("productionQuantity must be positive");
        if (scale < 0 || scale > 12) throw new IllegalArgumentException("scale must be between 0 and 12");
        Map<String, BomRequirement> result = new LinkedHashMap<>();
        for (BomLine line : lines) {
            Objects.requireNonNull(line, "BOM line");
            BigDecimal perUnit = line.quantity().divide(BigDecimal.ONE.subtract(line.scrapRate()), scale + 8, RoundingMode.HALF_UP);
            BigDecimal required = perUnit.multiply(productionQuantity).setScale(scale, RoundingMode.CEILING);
            BomRequirement previous = result.get(line.materialCode());
            if (previous != null) {
                if (!previous.unit().equals(line.unit())) throw new IllegalArgumentException("Conflicting units for material " + line.materialCode());
                BigDecimal mergedPerUnit = previous.perUnit().add(perUnit);
                BigDecimal mergedRequired = previous.requiredQuantity().add(required).setScale(scale, RoundingMode.CEILING);
                result.put(line.materialCode(), new BomRequirement(line.materialCode(), line.unit(), mergedPerUnit, mergedRequired));
            } else {
                result.put(line.materialCode(), new BomRequirement(line.materialCode(), line.unit(), perUnit, required));
            }
        }
        return List.copyOf(result.values());
    }
}
