package com.mom.manufacturing.persistence.inventory;

import java.math.BigDecimal;

public record InventoryBalanceReceipt(long tenantId, String materialCode, String warehouseCode,
        BigDecimal onHandQuantity, BigDecimal reservedQuantity, BigDecimal safetyStockQuantity,
        BigDecimal availableQuantity, long rowVersion) { }
