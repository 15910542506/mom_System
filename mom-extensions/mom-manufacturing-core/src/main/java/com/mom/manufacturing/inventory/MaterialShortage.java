package com.mom.manufacturing.inventory;

import java.math.BigDecimal;

public record MaterialShortage(String materialCode, String unit, BigDecimal requiredQuantity,
                               BigDecimal availableQuantity, BigDecimal shortageQuantity) { }
