package com.mom.manufacturing.persistence.purchasing;

import java.time.Instant;
import java.util.List;

public record PurchaseReceiptReceipt(long id,long tenantId,String receiptNo,long purchaseOrderId,
        String purchaseOrderNo,String receiptStatus,Instant receivedAt,Long receivedBy,String idempotencyKey,
        String remark,Instant postedAt,boolean replayed,List<PurchaseReceiptLineReceipt> lines) {
    public PurchaseReceiptReceipt { lines=List.copyOf(lines); }
}
