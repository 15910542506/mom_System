package com.mom.manufacturing.persistence.routing;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record RoutingRevisionDraftCommand(long tenantId, String routingCode, String parentMaterialCode,
                                          int revisionNo, LocalDate effectiveFrom, LocalDate effectiveTo,
                                          List<RoutingOperationCommand> operations) {
    public RoutingRevisionDraftCommand {
        if (tenantId <= 0) throw new IllegalArgumentException("tenantId must be positive");
        routingCode = required(routingCode, "routingCode", 64);
        parentMaterialCode = required(parentMaterialCode, "parentMaterialCode", 64);
        if (revisionNo <= 0) throw new IllegalArgumentException("revisionNo must be positive");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        if (effectiveTo != null && effectiveTo.isBefore(effectiveFrom))
            throw new IllegalArgumentException("effectiveTo must not be before effectiveFrom");
        operations = List.copyOf(Objects.requireNonNull(operations, "operations"));
        if (operations.isEmpty()) throw new IllegalArgumentException("A routing revision must contain operations");
        if (operations.stream().map(RoutingOperationCommand::operationNo).distinct().count() != operations.size())
            throw new IllegalArgumentException("Operation numbers must be unique");
        if (operations.stream().map(RoutingOperationCommand::operationCode).distinct().count() != operations.size())
            throw new IllegalArgumentException("Operation codes must be unique");
    }

    private static String required(String value, String name, int max) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        String normalized = value.trim();
        if (normalized.length() > max) throw new IllegalArgumentException(name + " exceeds " + max + " characters");
        return normalized;
    }
}
