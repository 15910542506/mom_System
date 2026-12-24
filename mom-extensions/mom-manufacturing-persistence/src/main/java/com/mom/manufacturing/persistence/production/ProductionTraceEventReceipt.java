package com.mom.manufacturing.persistence.production;

import java.time.LocalDateTime;

/** Immutable tenant-scoped production genealogy event. */
public record ProductionTraceEventReceipt(
        String eventNo,
        String eventType,
        String workOrderNo,
        int operationNo,
        String reportNo,
        long actorUserId,
        LocalDateTime eventAt,
        String eventSummary) { }
