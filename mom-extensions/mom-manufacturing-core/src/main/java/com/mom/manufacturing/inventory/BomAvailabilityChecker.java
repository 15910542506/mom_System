package com.mom.manufacturing.inventory;

import com.mom.manufacturing.bom.BomRequirement;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Compares exploded BOM demand with tenant-scoped stock after reservations and safety stock. */
public final class BomAvailabilityChecker {
    public List<MaterialShortage> findShortages(String tenantId, Collection<BomRequirement> requirements,
                                                 Collection<InventoryPosition> inventory) {
        String tenant = requireText(tenantId, "tenantId");
        Objects.requireNonNull(requirements, "requirements");
        Objects.requireNonNull(inventory, "inventory");

        Map<String, StockTotal> stock = new LinkedHashMap<>();
        for (InventoryPosition position : inventory) {
            Objects.requireNonNull(position, "inventory position");
            if (!position.tenantId().equals(tenant)) continue;
            StockTotal total = stock.computeIfAbsent(position.materialCode(),
                ignored -> new StockTotal(position.unit()));
            if (!total.unit.equals(position.unit()))
                throw new IllegalArgumentException("Conflicting inventory units for material " + position.materialCode());
            total.available = total.available.add(position.availableForProduction());
        }

        List<MaterialShortage> shortages = new ArrayList<>();
        for (BomRequirement requirement : requirements) {
            Objects.requireNonNull(requirement, "BOM requirement");
            if (requirement.requiredQuantity() == null || requirement.requiredQuantity().signum() < 0)
                throw new IllegalArgumentException("Required quantity must not be negative");
            StockTotal total = stock.get(requirement.materialCode());
            BigDecimal available = total == null ? BigDecimal.ZERO : total.available;
            if (total != null && !total.unit.equals(requirement.unit()))
                throw new IllegalArgumentException("BOM and inventory units differ for material " + requirement.materialCode());
            BigDecimal shortage = requirement.requiredQuantity().subtract(available).max(BigDecimal.ZERO);
            if (shortage.signum() > 0)
                shortages.add(new MaterialShortage(requirement.materialCode(), requirement.unit(),
                    requirement.requiredQuantity(), available, shortage));
        }
        return List.copyOf(shortages);
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }

    private static final class StockTotal {
        private final String unit;
        private BigDecimal available = BigDecimal.ZERO;
        private StockTotal(String unit) { this.unit = unit; }
    }
}
