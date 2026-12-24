package com.mom.manufacturing.persistence.purchasing;

import java.math.BigDecimal;

public record PurchaseReceiptLineReceipt(long id,int lineNo,long purchaseOrderLineId,
        BigDecimal receivedQuantity,BigDecimal acceptedQuantity,BigDecimal rejectedQuantity,
        Long inventoryTransactionId,String remark) { }
