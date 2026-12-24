package com.mom.manufacturing.persistence.material;

public record MaterialReceipt(long id, long tenantId, String materialCode, String materialName,
                              String materialType, String baseUnit, String materialStatus,
                              String specification) { }
