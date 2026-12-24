package com.mom.manufacturing.inventory;

import java.math.BigDecimal;
import java.util.Objects;

/** A tenant-owned stock snapshot for one material, warehouse and unit. */
public record InventoryPosition(String tenantId, String materialCode, String warehouseCode, String unit,
                                BigDecimal onHand, BigDecimal reserved, BigDecimal safetyStock) {
    public InventoryPosition {
        tenantId = requireText(tenantId, "tenantId");
        materialCode = requireText(materialCode, "materialCode");
        warehouseCode = requireText(warehouseCode, "warehouseCode");
        unit = requireText(unit, "unit");
        Objects.requireNonNull(onHand, "onHand");
        Objects.requireNonNull(reserved, "reserved");
        Objects.requireNonNull(safetyStock, "safetyStock");
        if (onHand.signum() < 0 || reserved.signum() < 0 || safetyStock.signum() < 0)
            throw new IllegalArgumentException("Inventory quantities must not be negative");
    }

    /** Stock available for new production demand after reservations and safety stock. */
    public BigDecimal availableForProduction() {
        return onHand.subtract(reserved).subtract(safetyStock).max(BigDecimal.ZERO);
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }
}
