package com.mom.manufacturing.persistence.purchasing;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PurchaseOrderLineReceipt(long id,int lineNo,String materialCode,String warehouseCode,
        BigDecimal orderedQuantity,BigDecimal receivedQuantity,BigDecimal rejectedQuantity,String unitCode,
        BigDecimal unitPrice,BigDecimal lineAmount,LocalDate expectedDate,String lineStatus,String remark) { }
