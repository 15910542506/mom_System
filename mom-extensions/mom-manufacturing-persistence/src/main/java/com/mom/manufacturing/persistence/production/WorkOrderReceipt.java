package com.mom.manufacturing.persistence.production;
import java.math.BigDecimal;
public record WorkOrderReceipt(long id,long tenantId,String workOrderNo,long productionOrderId,String productMaterialCode,
 BigDecimal plannedQuantity,BigDecimal completedQuantity,BigDecimal scrappedQuantity,String workOrderStatus,
 String lotNo,String assignedTeamCode,int operationCount) { }
