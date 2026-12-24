package com.mom.manufacturing.persistence.inventory;

import java.math.BigDecimal;
import java.util.Objects;

/** A single-warehouse, all-or-nothing reservation request. */
public record InventoryReservationCommand(
        long tenantId,
        String reservationNo,
        int reservationLineNo,
        String sourceDocumentType,
        String sourceDocumentNo,
        String materialCode,
        String warehouseCode,
        BigDecimal quantity) {
    public InventoryReservationCommand {
        if (tenantId <= 0) throw new IllegalArgumentException("tenantId must be positive");
        reservationNo = required(reservationNo, "reservationNo", 96);
        sourceDocumentType = required(sourceDocumentType, "sourceDocumentType", 32);
        sourceDocumentNo = required(sourceDocumentNo, "sourceDocumentNo", 96);
        materialCode = required(materialCode, "materialCode", 64);
        warehouseCode = required(warehouseCode, "warehouseCode", 64);
        if (reservationLineNo <= 0) throw new IllegalArgumentException("reservationLineNo must be positive");
        Objects.requireNonNull(quantity, "quantity");
        if (quantity.signum() <= 0) throw new IllegalArgumentException("quantity must be positive");
        if (quantity.scale() > 6) throw new IllegalArgumentException("quantity supports at most 6 decimal places");
    }

    private static String required(String value, String name, int maxLength) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        String normalized = value.trim();
        if (normalized.length() > maxLength) throw new IllegalArgumentException(name + " exceeds " + maxLength + " characters");
        return normalized;
    }
}
