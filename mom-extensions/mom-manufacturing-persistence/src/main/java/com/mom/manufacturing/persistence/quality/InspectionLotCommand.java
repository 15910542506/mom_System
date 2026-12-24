package com.mom.manufacturing.persistence.quality;
import java.math.BigDecimal;
public record InspectionLotCommand(long tenantId,String lotNo,long qualityPlanId,String inspectionType,
 String sourceDocumentType,String sourceDocumentNo,long sourceDocumentLineId,String materialCode,
 String warehouseCode,String batchNo,BigDecimal inspectionQuantity,long openedBy,String remark) {
 public InspectionLotCommand {
  if(tenantId<=0||qualityPlanId<=0||sourceDocumentLineId<=0||openedBy<=0)throw new IllegalArgumentException("tenant, plan, source line and actor IDs must be positive");
  require(lotNo,64,"lotNo");require(inspectionType,24,"inspectionType");require(sourceDocumentType,32,"sourceDocumentType");
  require(sourceDocumentNo,64,"sourceDocumentNo");require(materialCode,64,"materialCode");
  optional(warehouseCode,64,"warehouseCode");optional(batchNo,64,"batchNo");optional(remark,500,"remark");
  if(inspectionQuantity==null||inspectionQuantity.signum()<=0||inspectionQuantity.scale()>6||inspectionQuantity.precision()>20)
   throw new IllegalArgumentException("inspectionQuantity must be positive and fit DECIMAL(20,6)");
 }
 private static void require(String v,int max,String f){if(v==null||v.isBlank()||v.length()>max)throw new IllegalArgumentException(f+" is required and must not exceed "+max+" characters");}
 private static void optional(String v,int max,String f){if(v!=null&&v.length()>max)throw new IllegalArgumentException(f+" exceeds "+max+" characters");}
}
