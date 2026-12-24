package com.mom.manufacturing.routing;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Validates routing integrity and calculates standard labor/capacity minutes. */
public final class RoutingValidator {
    public List<RoutingOperation> validate(List<RoutingOperation> operations) {
        if (operations == null || operations.isEmpty()) throw new IllegalArgumentException("routing must contain operations");
        Set<Integer> sequences = new HashSet<>();
        Set<String> codes = new HashSet<>();
        for (RoutingOperation operation : operations) {
            if (operation == null) throw new IllegalArgumentException("routing operation must not be null");
            if (!sequences.add(operation.sequence())) throw new IllegalArgumentException("duplicate routing sequence " + operation.sequence());
            if (!codes.add(operation.operationCode())) throw new IllegalArgumentException("duplicate operation code " + operation.operationCode());
        }
        return operations.stream().sorted(Comparator.comparingInt(RoutingOperation::sequence)).toList();
    }

    public BigDecimal standardMinutes(List<RoutingOperation> operations, long lotSize) {
        if (lotSize <= 0) throw new IllegalArgumentException("lotSize must be positive");
        return validate(operations).stream().map(RoutingOperation::standardMinutes)
            .reduce(BigDecimal.ZERO, BigDecimal::add).multiply(BigDecimal.valueOf(lotSize));
    }
}
