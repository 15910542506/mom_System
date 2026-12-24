package com.mom.manufacturing.persistence.mrp;
import java.math.BigDecimal;
public record MrpSubstitutionReceipt(String parentMaterialCode,String sourceMaterialCode,String plannedMaterialCode,
 int priorityNo,BigDecimal conversionRatio,BigDecimal sourceQuantityPerParent,BigDecimal plannedQuantityPerParent) { }
