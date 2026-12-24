package com.mom.manufacturing.persistence.bom;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BomSubstituteReceipt(long id, long tenantId, long bomLineId, String parentMaterialCode,
                                   String componentMaterialCode, String substituteMaterialCode,
                                   int priorityNo, BigDecimal conversionRatio, String status,
                                   LocalDate effectiveFrom, LocalDate effectiveTo) { }
