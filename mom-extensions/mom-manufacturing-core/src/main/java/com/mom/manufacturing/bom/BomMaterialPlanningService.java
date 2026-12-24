package com.mom.manufacturing.bom;

import com.mom.manufacturing.inventory.InventoryPosition;
import com.mom.manufacturing.inventory.MaterialShortage;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Applies one effective substitute rule per exploded BOM line, then allocates
 * tenant-scoped available stock against the consolidated planned-material demand.
 * This is a read-only planning calculation; it does not reserve inventory.
 */
public final class BomMaterialPlanningService {
    private final BomSubstituteSelector substituteSelector;
    public BomMaterialPlanningService() { this(new BomSubstituteSelector()); }
    BomMaterialPlanningService(BomSubstituteSelector substituteSelector) {
        this.substituteSelector = Objects.requireNonNull(substituteSelector, "substituteSelector");
    }

    public BomMaterialPlanningResult plan(String tenantId, String parentMaterialCode,
            LocalDate productionDate, Collection<BomRequirement> requirements,
            Collection<BomSubstitute> substitutes, Collection<InventoryPosition> inventory) {
        String tenant = requireText(tenantId, "tenantId");
        String parent = requireText(parentMaterialCode, "parentMaterialCode");
        Objects.requireNonNull(productionDate, "productionDate");
        Objects.requireNonNull(requirements, "requirements");
        Objects.requireNonNull(substitutes, "substitutes");
        Objects.requireNonNull(inventory, "inventory");

        List<PlannedBomMaterial> planned = new ArrayList<>();
        Map<String, DemandTotal> demandByMaterial = new LinkedHashMap<>();
        for (BomRequirement requirement : requirements) {
            Objects.requireNonNull(requirement, "BOM requirement");
            String source = requireText(requirement.materialCode(), "requirement.materialCode");
            String unit = requireText(requirement.unit(), "requirement.unit");
            BigDecimal sourceQty = Objects.requireNonNull(requirement.requiredQuantity(), "requiredQuantity");
            if (sourceQty.signum() < 0) throw new IllegalArgumentException("requiredQuantity must not be negative");

            var selected = substituteSelector.select(tenant, parent, source, productionDate, substitutes);
            String target = selected.map(BomSubstitute::substituteMaterialCode).orElse(source);
            BigDecimal ratio = selected.map(BomSubstitute::conversionRatio).orElse(BigDecimal.ONE);
            BigDecimal targetQty = sourceQty.multiply(ratio);
            planned.add(new PlannedBomMaterial(source, target, unit, sourceQty, targetQty,
                selected.isPresent(), selected.map(BomSubstitute::priority).orElse(null),
                selected.map(BomSubstitute::conversionRatio).orElse(null)));
            DemandTotal total = demandByMaterial.computeIfAbsent(target, ignored -> new DemandTotal(unit));
            if (!total.unit.equals(unit))
                throw new IllegalArgumentException("Conflicting BOM units for planned material " + target);
            total.required = total.required.add(targetQty);
        }

        Map<String, StockTotal> stockByMaterial = new LinkedHashMap<>();
        for (InventoryPosition position : inventory) {
            Objects.requireNonNull(position, "inventory position");
            if (!position.tenantId().equals(tenant)) continue;
            StockTotal total = stockByMaterial.computeIfAbsent(position.materialCode(),
                ignored -> new StockTotal(position.unit()));
            if (!total.unit.equals(position.unit()))
                throw new IllegalArgumentException("Conflicting inventory units for material " + position.materialCode());
            total.available = total.available.add(position.availableForProduction());
        }

        List<MaterialShortage> shortages = new ArrayList<>();
        for (Map.Entry<String, DemandTotal> entry : demandByMaterial.entrySet()) {
            String material = entry.getKey();
            DemandTotal demand = entry.getValue();
            StockTotal stock = stockByMaterial.get(material);
            BigDecimal available = stock == null ? BigDecimal.ZERO : stock.available;
            if (stock != null && !stock.unit.equals(demand.unit))
                throw new IllegalArgumentException("BOM and inventory units differ for material " + material);
            BigDecimal shortage = demand.required.subtract(available).max(BigDecimal.ZERO);
            if (shortage.signum() > 0)
                shortages.add(new MaterialShortage(material, demand.unit, demand.required, available, shortage));
        }
        return new BomMaterialPlanningResult(planned, shortages);
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }
    private static final class DemandTotal {
        private final String unit; private BigDecimal required = BigDecimal.ZERO;
        private DemandTotal(String unit) { this.unit = unit; }
    }
    private static final class StockTotal {
        private final String unit; private BigDecimal available = BigDecimal.ZERO;
        private StockTotal(String unit) { this.unit = unit; }
    }
}
