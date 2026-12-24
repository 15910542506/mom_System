package com.mom.manufacturing.persistence.production;
import java.math.BigDecimal;
import java.time.LocalDate;
public record ProductionOrderReceipt(long id,long tenantId,String productionOrderNo,long salesOrderId,long salesOrderLineId,
 String productMaterialCode,BigDecimal plannedQuantity,BigDecimal completedQuantity,BigDecimal scrappedQuantity,
 String productionStatus,LocalDate plannedStartDate,LocalDate dueDate,long bomId,long routingId,String lotNo,int priorityNo,String remark) { }
