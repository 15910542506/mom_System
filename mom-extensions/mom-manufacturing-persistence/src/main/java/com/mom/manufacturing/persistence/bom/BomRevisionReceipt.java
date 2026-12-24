package com.mom.manufacturing.persistence.bom;

import java.time.LocalDate;

public record BomRevisionReceipt(long bomId, long tenantId, String bomCode, String parentMaterialCode,
                                 int revisionNo, String status, LocalDate effectiveFrom, LocalDate effectiveTo,
                                 int lineCount) { }
