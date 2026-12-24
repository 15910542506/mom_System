package com.mom.manufacturing.persistence.purchasing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record PurchaseReceiptPostCommand(long tenantId,String receiptNo,String idempotencyKey,
        String purchaseOrderNo,Instant receivedAt,Long receivedBy,String remark,List<Line> lines) {
    public PurchaseReceiptPostCommand {
        if(tenantId<=0) throw new IllegalArgumentException("tenantId must be positive");
        require(receiptNo,64,"receiptNo"); require(idempotencyKey,128,"idempotencyKey");
        require(purchaseOrderNo,64,"purchaseOrderNo"); Objects.requireNonNull(receivedAt,"receivedAt");
        if(receivedBy!=null&&receivedBy<=0) throw new IllegalArgumentException("receivedBy must be positive");
        if(remark!=null&&remark.length()>500) throw new IllegalArgumentException("remark exceeds 500 characters");
        lines=List.copyOf(Objects.requireNonNull(lines,"lines"));
        if(lines.isEmpty()||lines.size()>500) throw new IllegalArgumentException("receipt must contain 1..500 lines");
        java.util.HashSet<Long> lineIds=new java.util.HashSet<>();
        for(Line line:lines) if(!lineIds.add(line.purchaseOrderLineId()))
            throw new IllegalArgumentException("A purchase order line may appear only once in a receipt");
    }
    private static void require(String value,int max,String field) {
        if(value==null||value.isBlank()||value.length()>max)
            throw new IllegalArgumentException(field+" is required and must not exceed "+max+" characters");
    }
    public record Line(long purchaseOrderLineId,BigDecimal receivedQuantity,BigDecimal acceptedQuantity,
            BigDecimal rejectedQuantity,String remark) {
        public Line {
            if(purchaseOrderLineId<=0) throw new IllegalArgumentException("purchaseOrderLineId must be positive");
            Objects.requireNonNull(receivedQuantity,"receivedQuantity");
            Objects.requireNonNull(acceptedQuantity,"acceptedQuantity");
            Objects.requireNonNull(rejectedQuantity,"rejectedQuantity");
            if(receivedQuantity.signum()<=0||acceptedQuantity.signum()<0||rejectedQuantity.signum()<0
                    ||acceptedQuantity.add(rejectedQuantity).compareTo(receivedQuantity)!=0)
                throw new IllegalArgumentException("receivedQuantity must equal acceptedQuantity plus rejectedQuantity");
            if(receivedQuantity.scale()>6||acceptedQuantity.scale()>6||rejectedQuantity.scale()>6
                    ||receivedQuantity.precision()>20||acceptedQuantity.precision()>20||rejectedQuantity.precision()>20)
                throw new IllegalArgumentException("receipt quantities must fit DECIMAL(20,6)");
            if(remark!=null&&remark.length()>500) throw new IllegalArgumentException("line remark exceeds 500 characters");
        }
    }
}
