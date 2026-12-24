package com.mom.manufacturing.persistence.sales;
import java.math.BigDecimal;
import java.time.LocalDate;
public record SalesOrderLineReceipt(long id,int lineNo,String materialCode,BigDecimal orderedQuantity,
        BigDecimal shippedQuantity,String unitCode,BigDecimal unitPrice,BigDecimal lineAmount,
        LocalDate requestedDeliveryDate,String lineStatus,String remark) { }
