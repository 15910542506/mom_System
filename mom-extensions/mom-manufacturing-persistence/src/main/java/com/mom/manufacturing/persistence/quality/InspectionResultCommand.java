package com.mom.manufacturing.persistence.quality;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record InspectionResultCommand(long tenantId,String lotNo,String characteristicCode,int sampleNo,
 BigDecimal measuredValue,String attributeResult,long inspectorUserId,LocalDateTime inspectedAt,String remark) {
 public InspectionResultCommand {
  if(tenantId<=0||inspectorUserId<=0)throw new IllegalArgumentException("tenantId and inspectorUserId must be positive");
  require(lotNo,64,"lotNo");require(characteristicCode,64,"characteristicCode");
  if(sampleNo<=0)throw new IllegalArgumentException("sampleNo must be positive");
  if(attributeResult!=null&&!attributeResult.matches("PASS|FAIL"))throw new IllegalArgumentException("attributeResult must be PASS or FAIL");
  if(measuredValue!=null&&(measuredValue.precision()>20||measuredValue.scale()>6))throw new IllegalArgumentException("measuredValue must fit DECIMAL(20,6)");
  if(inspectedAt==null)throw new IllegalArgumentException("inspectedAt is required");
  if(remark!=null&&remark.length()>500)throw new IllegalArgumentException("remark exceeds 500 characters");
 }
 private static void require(String v,int max,String f){if(v==null||v.isBlank()||v.length()>max)throw new IllegalArgumentException(f+" is required and must not exceed "+max+" characters");}
}
