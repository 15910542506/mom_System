package com.mom.manufacturing.persistence.production;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record WorkReportCommand(long tenantId,String reportNo,String idempotencyKey,String workOrderNo,int operationNo,
 BigDecimal goodQuantity,BigDecimal scrapQuantity,long operatorUserId,String shiftCode,LocalDateTime reportedAt,String remark) {
 public WorkReportCommand {
  if(tenantId<=0||operatorUserId<=0)throw new IllegalArgumentException("tenantId and operatorUserId must be positive");
  require(reportNo,64,"reportNo");require(idempotencyKey,128,"idempotencyKey");require(workOrderNo,64,"workOrderNo");require(shiftCode,24,"shiftCode");
  if(operationNo<=0)throw new IllegalArgumentException("operationNo must be positive");
  if(goodQuantity==null||scrapQuantity==null||goodQuantity.signum()<0||scrapQuantity.signum()<0||goodQuantity.add(scrapQuantity).signum()<=0||goodQuantity.scale()>6||scrapQuantity.scale()>6||goodQuantity.precision()>20||scrapQuantity.precision()>20)throw new IllegalArgumentException("report quantities must be non-negative, fit scale 6 and have a positive total");
  if(reportedAt==null)throw new IllegalArgumentException("reportedAt is required");
  if(remark!=null&&remark.length()>500)throw new IllegalArgumentException("remark exceeds 500 characters");
 }
 private static void require(String v,int max,String f){if(v==null||v.isBlank()||v.length()>max)throw new IllegalArgumentException(f+" is required and must not exceed "+max+" characters");}
}
