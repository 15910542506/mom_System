package com.mom.manufacturing.persistence.inventory;

import java.math.BigDecimal;
import java.util.Objects;

public record InventoryMovementCommand(long tenantId, String transactionNo, String idempotencyKey,
        String materialCode, String warehouseCode, Type type, BigDecimal quantityDelta,
        String sourceDocumentType, String sourceDocumentNo, Long actorUserId, String remark, String lotNo) {
    public InventoryMovementCommand(long tenantId,String transactionNo,String idempotencyKey,String materialCode,
            String warehouseCode,Type type,BigDecimal quantityDelta,String sourceDocumentType,String sourceDocumentNo,
            Long actorUserId,String remark) {
        this(tenantId,transactionNo,idempotencyKey,materialCode,warehouseCode,type,quantityDelta,
                sourceDocumentType,sourceDocumentNo,actorUserId,remark,null);
    }
    public enum Type { RECEIPT, ISSUE, RETURN, ADJUSTMENT }

    public InventoryMovementCommand {
        if (tenantId <= 0) throw new IllegalArgumentException("tenantId must be positive");
        require(transactionNo, 96, "transactionNo");
        require(idempotencyKey, 128, "idempotencyKey");
        require(materialCode, 64, "materialCode");
        require(warehouseCode, 64, "warehouseCode");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(quantityDelta, "quantityDelta");
        if (quantityDelta.signum() == 0) throw new IllegalArgumentException("quantityDelta must not be zero");
        if ((type == Type.RECEIPT || type == Type.RETURN) && quantityDelta.signum() < 0)
            throw new IllegalArgumentException(type + " quantityDelta must be positive");
        if (type == Type.ISSUE && quantityDelta.signum() > 0)
            throw new IllegalArgumentException("ISSUE quantityDelta must be negative");
        if (quantityDelta.scale() > 6 || quantityDelta.precision() > 20)
            throw new IllegalArgumentException("quantityDelta exceeds DECIMAL(20,6)");
        if (sourceDocumentType != null && sourceDocumentType.length() > 32)
            throw new IllegalArgumentException("sourceDocumentType exceeds 32 characters");
        if (sourceDocumentNo != null && sourceDocumentNo.length() > 96)
            throw new IllegalArgumentException("sourceDocumentNo exceeds 96 characters");
        if (remark != null && remark.length() > 500) throw new IllegalArgumentException("remark exceeds 500 characters");
        if (lotNo != null && (lotNo.isBlank() || lotNo.length() > 64)) throw new IllegalArgumentException("lotNo must be non-blank and at most 64 characters");
    }

    private static void require(String value, int max, String field) {
        if (value == null || value.isBlank() || value.length() > max)
            throw new IllegalArgumentException(field + " is required and must not exceed " + max + " characters");
    }
}
