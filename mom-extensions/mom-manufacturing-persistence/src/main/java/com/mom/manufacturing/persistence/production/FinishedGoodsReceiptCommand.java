package com.mom.manufacturing.persistence.production;

import java.math.BigDecimal;
import java.time.Instant;

public record FinishedGoodsReceiptCommand(long tenantId,String receiptNo,String idempotencyKey,
        String workOrderNo,String warehouseCode,String lotNo,BigDecimal quantity,long actorUserId,
        Instant receivedAt,String remark) {
    public FinishedGoodsReceiptCommand {
        if(tenantId<=0||actorUserId<=0) throw new IllegalArgumentException("tenantId and actorUserId must be positive");
        require(receiptNo,64,"receiptNo"); require(idempotencyKey,128,"idempotencyKey");
        require(workOrderNo,64,"workOrderNo"); require(warehouseCode,64,"warehouseCode"); require(lotNo,64,"lotNo");
        if(quantity==null||quantity.signum()<=0||quantity.scale()>6||quantity.precision()>20)
            throw new IllegalArgumentException("quantity must be positive DECIMAL(20,6)");
        if(receivedAt==null) throw new IllegalArgumentException("receivedAt is required");
        if(remark!=null&&remark.length()>500) throw new IllegalArgumentException("remark exceeds 500 characters");
    }
    private static void require(String v,int max,String field) {
        if(v==null||v.isBlank()||v.length()>max) throw new IllegalArgumentException(field+" is required and must not exceed "+max);
    }
}
