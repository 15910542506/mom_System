package com.mom.manufacturing.persistence.inventory;

import java.math.BigDecimal;

public record InventoryReservationReceipt(
        String reservationNo,
        int reservationLineNo,
        String materialCode,
        String warehouseCode,
        BigDecimal reservedQuantity,
        Status status) {
    public enum Status { RESERVED, RELEASED, CONSUMED }
}
