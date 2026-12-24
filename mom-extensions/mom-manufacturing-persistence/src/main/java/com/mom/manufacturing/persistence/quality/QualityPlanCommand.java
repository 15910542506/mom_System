package com.mom.manufacturing.persistence.quality;

import java.time.LocalDate;
import java.util.List;

public record QualityPlanCommand(long tenantId,String planCode,String planName,String materialCode,
        String inspectionType,int revisionNo,LocalDate effectiveFrom,LocalDate effectiveTo,
        String samplingMethod,String remark,List<Characteristic> characteristics) {
    public QualityPlanCommand {
        characteristics=List.copyOf(characteristics);
    }
    public record Characteristic(String code,String name,String type,String unitCode,
            java.math.BigDecimal lowerSpec,java.math.BigDecimal upperSpec,int sampleSize,
            int acceptanceNumber,int sequenceNo,String inspectionMethod,boolean required,String remark) { }
}
