package com.mom.manufacturing.persistence.quality;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record QualityPlanReceipt(long id,long tenantId,String planCode,String planName,String materialCode,
        String inspectionType,int revisionNo,String planStatus,LocalDate effectiveFrom,LocalDate effectiveTo,
        String samplingMethod,String remark,List<Characteristic> characteristics) {
    public QualityPlanReceipt { characteristics=List.copyOf(characteristics); }
    public record Characteristic(long id,String code,String name,String type,String unitCode,
            BigDecimal lowerSpec,BigDecimal upperSpec,int sampleSize,int acceptanceNumber,
            int sequenceNo,String inspectionMethod,boolean required,String remark) { }
}
