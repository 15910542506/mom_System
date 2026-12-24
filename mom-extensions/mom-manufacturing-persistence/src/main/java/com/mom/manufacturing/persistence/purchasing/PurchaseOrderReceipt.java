package com.mom.manufacturing.persistence.purchasing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PurchaseOrderReceipt(long id,long tenantId,String purchaseOrderNo,String supplierCode,
        LocalDate orderDate,LocalDate expectedDate,String orderStatus,String currencyCode,
        BigDecimal exchangeRate,BigDecimal totalAmount,Long buyerUserId,Long approvedBy,
        java.time.Instant approvedAt,String remark,List<PurchaseOrderLineReceipt> lines) {
    public PurchaseOrderReceipt { lines=List.copyOf(lines); }
}
