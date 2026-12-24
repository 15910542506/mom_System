package com.mom.manufacturing.persistence.inventory;

import java.math.BigDecimal;
import java.util.List;

public record WorkOrderMaterialRequestCommand(
        long tenantId, String requestNo, RequestType requestType, String workOrderNo,
        int operationNo, long requestedBy, List<Line> lines, String remark) {
    public enum RequestType { ISSUE, RETURN, SUPPLEMENT }
    public record Line(int lineNo, String materialCode, String warehouseCode, String lotNo,
                       BigDecimal quantity, String remark) { }
    public WorkOrderMaterialRequestCommand {
        if (tenantId <= 0 || requestedBy <= 0) throw new IllegalArgumentException("tenantId/requestedBy must be positive");
        require(requestNo, 64, "requestNo");
        require(workOrderNo, 64, "workOrderNo");
        if (operationNo <= 0) throw new IllegalArgumentException("operationNo must be positive");
        if (requestType == null) throw new IllegalArgumentException("requestType is required");
        if (lines == null || lines.isEmpty()) throw new IllegalArgumentException("at least one material line is required");
        if (lines.size() > 200) throw new IllegalArgumentException("at most 200 material lines are allowed");
        for (Line line : lines) {
            if (line == null || line.lineNo() <= 0) throw new IllegalArgumentException("lineNo must be positive");
            require(line.materialCode(),64,"materialCode");
            require(line.warehouseCode(),64,"warehouseCode");
            require(line.lotNo(),64,"lotNo");
            if (line.quantity() == null || line.quantity().signum() <= 0
                    || line.quantity().scale() > 6 || line.quantity().precision() > 20)
                throw new IllegalArgumentException("quantity must be positive DECIMAL(20,6)");
        }
        if (lines.stream().map(Line::lineNo).distinct().count() != lines.size())
            throw new IllegalArgumentException("lineNo must be unique within request");
    }
    private static void require(String value,int max,String field) {
        if (value == null || value.isBlank() || value.length() > max)
            throw new IllegalArgumentException(field + " is required and must not exceed " + max);
    }
}
