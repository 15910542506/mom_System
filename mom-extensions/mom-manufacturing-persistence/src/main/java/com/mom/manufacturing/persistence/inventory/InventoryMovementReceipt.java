package com.mom.manufacturing.persistence.inventory;

import java.math.BigDecimal;

public record InventoryMovementReceipt(String transactionNo, String idempotencyKey, String materialCode,
        String warehouseCode, InventoryMovementCommand.Type type, BigDecimal quantityDelta,
        BigDecimal onHandQuantity, BigDecimal reservedQuantity, long rowVersion, boolean replayed) { }
