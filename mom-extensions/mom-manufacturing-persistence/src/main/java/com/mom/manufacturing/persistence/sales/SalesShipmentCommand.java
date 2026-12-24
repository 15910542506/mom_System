package com.mom.manufacturing.persistence.sales;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record SalesShipmentCommand(long tenantId,String shipmentNo,String idempotencyKey,String salesOrderNo,
        Instant shippedAt,long shippedBy,String remark,List<Line> lines) {
    public SalesShipmentCommand {
        if(tenantId<=0||shippedBy<=0) throw new IllegalArgumentException("tenantId and shippedBy must be positive");
        require(shipmentNo,64,"shipmentNo"); require(idempotencyKey,128,"idempotencyKey"); require(salesOrderNo,64,"salesOrderNo");
        Objects.requireNonNull(shippedAt,"shippedAt");
        if(remark!=null&&remark.length()>500) throw new IllegalArgumentException("remark exceeds 500 characters");
        lines=List.copyOf(Objects.requireNonNull(lines,"lines"));
        if(lines.isEmpty()||lines.size()>200) throw new IllegalArgumentException("shipment must contain 1..200 lines");
        HashSet<Integer> numbers=new HashSet<>();
        for(Line line:lines) if(!numbers.add(line.lineNo())) throw new IllegalArgumentException("lineNo must be unique");
    }
    private static void require(String v,int max,String field) {
        if(v==null||v.isBlank()||v.length()>max) throw new IllegalArgumentException(field+" is required and must not exceed "+max);
    }
    public record Line(int lineNo,long salesOrderLineId,String warehouseCode,String lotNo,
            BigDecimal quantity,String remark) {
        public Line {
            if(lineNo<=0||salesOrderLineId<=0) throw new IllegalArgumentException("lineNo and salesOrderLineId must be positive");
            require(warehouseCode,64,"warehouseCode"); require(lotNo,64,"lotNo");
            if(quantity==null||quantity.signum()<=0||quantity.scale()>6||quantity.precision()>20)
                throw new IllegalArgumentException("quantity must be positive DECIMAL(20,6)");
            if(remark!=null&&remark.length()>500) throw new IllegalArgumentException("line remark exceeds 500 characters");
        }
    }
}
