package com.mom.manufacturing.persistence.production;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record WorkReportReceipt(long id,long tenantId,String reportNo,String workOrderNo,int operationNo,
 BigDecimal goodQuantity,BigDecimal scrapQuantity,String idempotencyKey,LocalDateTime reportedAt,boolean replayed) { }
