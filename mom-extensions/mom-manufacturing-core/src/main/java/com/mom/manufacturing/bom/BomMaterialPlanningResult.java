package com.mom.manufacturing.bom;

import com.mom.manufacturing.inventory.MaterialShortage;
import java.util.List;

/** Substitution trace and net shortages for a production-date BOM material plan. */
public record BomMaterialPlanningResult(List<PlannedBomMaterial> plannedMaterials,
                                         List<MaterialShortage> shortages) {
    public BomMaterialPlanningResult {
        plannedMaterials = List.copyOf(plannedMaterials);
        shortages = List.copyOf(shortages);
    }
}
