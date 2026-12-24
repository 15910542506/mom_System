package com.mom.manufacturing.persistence.quality;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record InspectionResultReceipt(long id,int sampleNo,String characteristicCode,String characteristicName,
 BigDecimal measuredValue,String attributeResult,String resultStatus,long inspectorUserId,LocalDateTime inspectedAt,String remark) { }
