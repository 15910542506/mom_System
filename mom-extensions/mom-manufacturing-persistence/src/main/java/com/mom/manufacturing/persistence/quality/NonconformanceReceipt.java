package com.mom.manufacturing.persistence.quality;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record NonconformanceReceipt(long id,long tenantId,String ncrNo,String lotNo,String defectCode,String severity,
 BigDecimal defectQuantity,String disposition,String status,LocalDateTime openedAt,LocalDateTime dispositionAt,
 LocalDateTime closedAt,String remark,String reworkWorkOrderNo) {
 public NonconformanceReceipt(long id,long tenantId,String ncrNo,String lotNo,String defectCode,String severity,
  BigDecimal defectQuantity,String disposition,String status,LocalDateTime openedAt,LocalDateTime dispositionAt,
  LocalDateTime closedAt,String remark) {
  this(id,tenantId,ncrNo,lotNo,defectCode,severity,defectQuantity,disposition,status,openedAt,dispositionAt,closedAt,remark,null);
 }
}
