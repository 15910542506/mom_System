package com.mom.manufacturing.persistence.mrp;
import com.mom.manufacturing.bom.BomRequirement;
import com.mom.manufacturing.inventory.MaterialShortage;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
public record MrpPlanningReceipt(long tenantId,String parentMaterialCode,BigDecimal productionQuantity,
 LocalDate productionDate,List<BomRequirement> requirements,List<MaterialShortage> shortages,
 List<MrpSubstitutionReceipt> substitutions,List<MrpPurchaseSuggestion> purchaseSuggestions) {
 public MrpPlanningReceipt {
  requirements=List.copyOf(requirements);shortages=List.copyOf(shortages);
  substitutions=List.copyOf(substitutions);purchaseSuggestions=List.copyOf(purchaseSuggestions);
 }
}
