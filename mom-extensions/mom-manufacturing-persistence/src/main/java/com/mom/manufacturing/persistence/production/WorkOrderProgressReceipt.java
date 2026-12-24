package com.mom.manufacturing.persistence.production;

import java.math.BigDecimal;
import java.util.List;

/** Tenant-scoped work-order progress snapshot with immutable operation totals. */
public record WorkOrderProgressReceipt(
        String workOrderNo,
        String workOrderStatus,
        BigDecimal plannedQuantity,
        BigDecimal completedQuantity,
        BigDecimal scrappedQuantity,
        List<OperationProgress> operations) {
    public WorkOrderProgressReceipt {
        operations = List.copyOf(operations);
    }

    public record OperationProgress(
            int operationNo,
            String operationCode,
            String operationName,
            String operationStatus,
            BigDecimal plannedQuantity,
            BigDecimal completedQuantity,
            BigDecimal scrappedQuantity,
            long reportCount,
            long operationId) {
        public OperationProgress(int operationNo,String operationCode,String operationName,String operationStatus,
                BigDecimal plannedQuantity,BigDecimal completedQuantity,BigDecimal scrappedQuantity,long reportCount) {
            this(operationNo,operationCode,operationName,operationStatus,plannedQuantity,completedQuantity,
                    scrappedQuantity,reportCount,0L);
        }
    }
}
