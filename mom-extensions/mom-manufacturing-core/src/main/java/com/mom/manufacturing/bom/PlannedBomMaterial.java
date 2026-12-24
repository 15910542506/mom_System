package com.mom.manufacturing.bom;

import java.math.BigDecimal;

/** One source BOM line after applying at most one effective substitute rule. */
public record PlannedBomMaterial(String sourceMaterialCode, String plannedMaterialCode, String unit,
                                 BigDecimal sourceRequiredQuantity, BigDecimal plannedRequiredQuantity,
                                 boolean substituted, Integer substitutePriority,
                                 BigDecimal conversionRatio) { }
