package com.mom.manufacturing.bom;

import java.math.BigDecimal;

public record BomRequirement(String materialCode, String unit, BigDecimal perUnit,
                             BigDecimal requiredQuantity) { }
