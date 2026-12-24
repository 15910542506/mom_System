package com.mom.manufacturing.persistence.purchasing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record PurchaseOrderDraftCommand(long tenantId, String purchaseOrderNo, String supplierCode,
        LocalDate orderDate, LocalDate expectedDate, String currencyCode, BigDecimal exchangeRate,
        Long buyerUserId, String remark, List<Line> lines) {
    public PurchaseOrderDraftCommand {
        if (tenantId <= 0) throw new IllegalArgumentException("tenantId must be positive");
        require(purchaseOrderNo,64,"purchaseOrderNo");
        require(supplierCode,64,"supplierCode");
        Objects.requireNonNull(orderDate,"orderDate");
        if (expectedDate != null && expectedDate.isBefore(orderDate))
            throw new IllegalArgumentException("expectedDate must not be before orderDate");
        if (currencyCode == null || !currencyCode.matches("[A-Z]{3}"))
            throw new IllegalArgumentException("currencyCode must be a three-letter uppercase code");
        Objects.requireNonNull(exchangeRate,"exchangeRate");
        if (exchangeRate.signum() <= 0 || exchangeRate.scale() > 8 || exchangeRate.precision() > 18)
            throw new IllegalArgumentException("exchangeRate must be positive and fit DECIMAL(18,8)");
        if (buyerUserId != null && buyerUserId <= 0) throw new IllegalArgumentException("buyerUserId must be positive");
        if (remark != null && remark.length() > 500) throw new IllegalArgumentException("remark exceeds 500 characters");
        lines = List.copyOf(Objects.requireNonNull(lines,"lines"));
        if (lines.isEmpty() || lines.size() > 500) throw new IllegalArgumentException("purchase order must contain 1..500 lines");
    }
    private static void require(String value,int max,String field) {
        if(value==null||value.isBlank()||value.length()>max)
            throw new IllegalArgumentException(field+" is required and must not exceed "+max+" characters");
    }
    public record Line(String materialCode,String warehouseCode,BigDecimal quantity,String unitCode,
            BigDecimal unitPrice,LocalDate expectedDate,String remark) {
        public Line {
            require(materialCode,64,"materialCode");
            require(warehouseCode,64,"warehouseCode");
            Objects.requireNonNull(quantity,"quantity");
            if(quantity.signum()<=0||quantity.scale()>6||quantity.precision()>20)
                throw new IllegalArgumentException("quantity must be positive and fit DECIMAL(20,6)");
            require(unitCode,16,"unitCode");
            Objects.requireNonNull(unitPrice,"unitPrice");
            if(unitPrice.signum()<0||unitPrice.scale()>6||unitPrice.precision()>20)
                throw new IllegalArgumentException("unitPrice must be non-negative and fit DECIMAL(20,6)");
            if(remark!=null&&remark.length()>500) throw new IllegalArgumentException("line remark exceeds 500 characters");
        }
    }
}
