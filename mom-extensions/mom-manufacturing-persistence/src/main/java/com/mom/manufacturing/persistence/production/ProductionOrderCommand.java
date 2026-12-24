package com.mom.manufacturing.persistence.production;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
public record ProductionOrderCommand(long tenantId,String productionOrderNo,long salesOrderId,long salesOrderLineId,
 String productMaterialCode,BigDecimal plannedQuantity,LocalDate plannedStartDate,LocalDate dueDate,
 long bomId,long routingId,String lotNo,int priorityNo,String remark) {
 public ProductionOrderCommand {
  if(tenantId<=0||salesOrderId<=0||salesOrderLineId<=0||bomId<=0||routingId<=0) throw new IllegalArgumentException("tenant and source/revision IDs must be positive");
  require(productionOrderNo,64,"productionOrderNo");require(productMaterialCode,64,"productMaterialCode");
  Objects.requireNonNull(plannedQuantity,"plannedQuantity");
  if(plannedQuantity.signum()<=0||plannedQuantity.scale()>6||plannedQuantity.precision()>20)throw new IllegalArgumentException("plannedQuantity must be positive and fit DECIMAL(20,6)");
  Objects.requireNonNull(dueDate,"dueDate");
  if(plannedStartDate!=null&&plannedStartDate.isAfter(dueDate))throw new IllegalArgumentException("plannedStartDate must not be after dueDate");
  if(priorityNo<1||priorityNo>9)throw new IllegalArgumentException("priorityNo must be 1..9");
  if(lotNo!=null&&lotNo.length()>64)throw new IllegalArgumentException("lotNo exceeds 64 characters");
  if(remark!=null&&remark.length()>500)throw new IllegalArgumentException("remark exceeds 500 characters");
 }
 private static void require(String v,int max,String f){if(v==null||v.isBlank()||v.length()>max)throw new IllegalArgumentException(f+" is required and must not exceed "+max+" characters");}
}
