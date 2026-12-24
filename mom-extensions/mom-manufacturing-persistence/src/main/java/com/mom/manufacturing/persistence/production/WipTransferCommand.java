package com.mom.manufacturing.persistence.production;

import java.math.BigDecimal;

public record WipTransferCommand(long tenantId, String transferNo, String idempotencyKey,
        String workOrderNo, int fromOperationNo, int toOperationNo, BigDecimal quantity,
        long actorUserId, String remark) {
    public WipTransferCommand {
        if (tenantId <= 0 || actorUserId <= 0) throw new IllegalArgumentException("tenantId and actorUserId must be positive");
        require(transferNo,64,"transferNo"); require(idempotencyKey,128,"idempotencyKey");
        require(workOrderNo,64,"workOrderNo");
        if (fromOperationNo <= 0 || toOperationNo <= fromOperationNo)
            throw new IllegalArgumentException("WIP must move from a lower to a higher operation number");
        if (quantity == null || quantity.signum() <= 0 || quantity.scale() > 6 || quantity.precision() > 20)
            throw new IllegalArgumentException("quantity must be positive DECIMAL(20,6)");
        if (remark != null && remark.length() > 500) throw new IllegalArgumentException("remark exceeds 500 characters");
    }
    private static void require(String v,int max,String f) {
        if (v == null || v.isBlank() || v.length() > max) throw new IllegalArgumentException(f+" is required and must not exceed "+max);
    }
}
