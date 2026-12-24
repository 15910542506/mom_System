package com.mom.manufacturing.persistence.inventory;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InventoryTransactionReceipt(long id, long tenantId, String transactionNo, String idempotencyKey,
        String materialCode, String warehouseCode, String transactionType, BigDecimal quantityDelta,
        String sourceDocumentType, String sourceDocumentNo, LocalDateTime occurredAt,
        Long actorUserId, String remark) { }
