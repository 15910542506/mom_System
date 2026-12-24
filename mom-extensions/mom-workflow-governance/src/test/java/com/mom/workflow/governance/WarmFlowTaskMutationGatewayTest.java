package com.mom.workflow.governance;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class WarmFlowTaskMutationGatewayTest {
    @Test void taskOperationRejectsNonTaskOperationTypes() {
        var gateway = new WarmFlowTaskMutationGateway(new WorkflowMutationBoundary(null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> gateway.taskOperation(
            10, WorkflowOperation.COMPLETE, List.of(), "trace", () -> {}));
    }
    @Test void batchRequestsRejectMissingAndInvalidReassignmentTargets() {
        assertThrows(IllegalArgumentException.class,
            () -> new WorkflowBatchOperationRequest(List.of(10L), WorkflowOperation.REASSIGN, List.of()));
        assertThrows(IllegalArgumentException.class,
            () -> new WorkflowBatchOperationRequest(List.of(10L), WorkflowOperation.REASSIGN, List.of(0L)));
    }
    @Test void urgeBatchDoesNotAcceptRecipientOverrides() {
        assertThrows(IllegalArgumentException.class,
            () -> new WorkflowBatchOperationRequest(List.of(10L), WorkflowOperation.URGE, List.of(2L)));
    }
}
