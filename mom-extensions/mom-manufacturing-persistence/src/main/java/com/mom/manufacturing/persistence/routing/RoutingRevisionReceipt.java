package com.mom.manufacturing.persistence.routing;

import java.time.LocalDate;
import java.util.List;

public record RoutingRevisionReceipt(long routingId, long tenantId, String routingCode,
                                     String parentMaterialCode, int revisionNo, String status,
                                     LocalDate effectiveFrom, LocalDate effectiveTo,
                                     List<RoutingOperationReceipt> operations) {
    public RoutingRevisionReceipt {
        operations = List.copyOf(operations);
    }
}
