package com.mom.manufacturing.persistence.routing;

import java.math.BigDecimal;

public record RoutingOperationCommand(int operationNo, String operationCode, String operationName,
                                      String workCenterCode, BigDecimal standardSetupMinutes,
                                      BigDecimal standardRunMinutes, boolean outsource) {
    public RoutingOperationCommand {
        if (operationNo <= 0) throw new IllegalArgumentException("operationNo must be positive");
        operationCode = required(operationCode, "operationCode", 64);
        operationName = required(operationName, "operationName", 160);
        workCenterCode = workCenterCode == null || workCenterCode.isBlank()
                ? null : required(workCenterCode, "workCenterCode", 64);
        if (standardSetupMinutes == null || standardSetupMinutes.signum() < 0
                || standardSetupMinutes.scale() > 3)
            throw new IllegalArgumentException("standardSetupMinutes must be non-negative with at most 3 decimals");
        if (standardRunMinutes == null || standardRunMinutes.signum() < 0
                || standardRunMinutes.scale() > 3)
            throw new IllegalArgumentException("standardRunMinutes must be non-negative with at most 3 decimals");
    }

    private static String required(String value, String name, int max) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        String normalized = value.trim();
        if (normalized.length() > max) throw new IllegalArgumentException(name + " exceeds " + max + " characters");
        return normalized;
    }
}
