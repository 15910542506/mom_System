package com.mom.manufacturing.persistence.quality;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
public record InspectionLotReceipt(long id,long tenantId,String lotNo,long qualityPlanId,String inspectionType,
 String sourceDocumentType,String sourceDocumentNo,Long sourceDocumentLineId,String materialCode,String batchNo,
 BigDecimal inspectionQuantity,int inspectedQuantity,BigDecimal passedQuantity,BigDecimal failedQuantity,
 String lotStatus,LocalDateTime openedAt,String nonconformanceNo,List<InspectionResultReceipt> results) {
 public InspectionLotReceipt { results=List.copyOf(results); }
}
