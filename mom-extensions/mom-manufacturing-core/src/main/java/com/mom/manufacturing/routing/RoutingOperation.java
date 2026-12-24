package com.mom.manufacturing.routing;

import java.math.BigDecimal;

public record RoutingOperation(int sequence, String operationCode, String operationName,
                               String workCenterCode, BigDecimal standardMinutes) {
    public RoutingOperation {
        if (sequence <= 0) throw new IllegalArgumentException("sequence must be positive");
        operationCode = required(operationCode, "operationCode");
        operationName = required(operationName, "operationName");
        workCenterCode = required(workCenterCode, "workCenterCode");
        if (standardMinutes == null || standardMinutes.signum() <= 0)
            throw new IllegalArgumentException("standardMinutes must be positive");
    }
    private static String required(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }
}
