package com.mom.manufacturing.persistence.material;

public record WarehouseReceipt(long id, long tenantId, String warehouseCode, String warehouseName,
                               String warehouseStatus, Long organizationId) { }
