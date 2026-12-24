package com.mom.manufacturing.persistence.sales;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
public record SalesOrderReceipt(long id,long tenantId,String salesOrderNo,String customerCode,LocalDate orderDate,
        LocalDate requestedDeliveryDate,String orderStatus,String currencyCode,BigDecimal totalAmount,String remark,
        List<SalesOrderLineReceipt> lines) {
    public SalesOrderReceipt { lines=List.copyOf(lines); }
}
