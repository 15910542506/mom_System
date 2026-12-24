package com.mom.manufacturing.persistence.sales;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record SalesOrderDraftCommand(long tenantId,String salesOrderNo,String customerCode,LocalDate orderDate,
        LocalDate requestedDeliveryDate,String currencyCode,String remark,List<Line> lines) {
    public SalesOrderDraftCommand {
        if(tenantId<=0) throw new IllegalArgumentException("tenantId must be positive");
        require(salesOrderNo,64,"salesOrderNo"); require(customerCode,64,"customerCode");
        Objects.requireNonNull(orderDate,"orderDate");
        if(requestedDeliveryDate!=null&&requestedDeliveryDate.isBefore(orderDate))
            throw new IllegalArgumentException("requestedDeliveryDate must not be before orderDate");
        if(currencyCode==null||!currencyCode.matches("[A-Z]{3}"))
            throw new IllegalArgumentException("currencyCode must be a three-letter uppercase code");
        if(remark!=null&&remark.length()>500) throw new IllegalArgumentException("remark exceeds 500 characters");
        lines=List.copyOf(Objects.requireNonNull(lines,"lines"));
        if(lines.isEmpty()||lines.size()>500) throw new IllegalArgumentException("sales order must contain 1..500 lines");
    }
    private static void require(String v,int max,String f) {
        if(v==null||v.isBlank()||v.length()>max) throw new IllegalArgumentException(f+" is required and must not exceed "+max+" characters");
    }
    public record Line(String materialCode,BigDecimal quantity,String unitCode,BigDecimal unitPrice,
            LocalDate requestedDeliveryDate,String remark) {
        public Line {
            require(materialCode,64,"materialCode"); require(unitCode,16,"unitCode");
            Objects.requireNonNull(quantity,"quantity");
            if(quantity.signum()<=0||quantity.scale()>6||quantity.precision()>20)
                throw new IllegalArgumentException("quantity must be positive and fit DECIMAL(20,6)");
            Objects.requireNonNull(unitPrice,"unitPrice");
            if(unitPrice.signum()<0||unitPrice.scale()>6||unitPrice.precision()>20)
                throw new IllegalArgumentException("unitPrice must be non-negative and fit DECIMAL(20,6)");
            if(remark!=null&&remark.length()>500) throw new IllegalArgumentException("line remark exceeds 500 characters");
        }
    }
}
