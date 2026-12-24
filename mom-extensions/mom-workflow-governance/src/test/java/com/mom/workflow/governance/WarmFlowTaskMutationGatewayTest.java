package com.mom.workflow.governance;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class WarmFlowTaskMutationGatewayTest {
    @Test void reassignmentRequiresAValidTargetUser() {
        assertThrows(IllegalArgumentException.class,
            () -> new WorkflowBatchOperationRequest(List.of(10L), WorkflowOperation.REASSIGN, List.of()));
        assertThrows(IllegalArgumentException.class,
            () -> new WorkflowBatchOperationRequest(List.of(10L), WorkflowOperation.REASSIGN, List.of(0L)));
        assertDoesNotThrow(() -> new WorkflowBatchOperationRequest(
            List.of(10L, 11L), WorkflowOperation.REASSIGN, List.of(22L)));
    }
    @Test void reminderBatchDoesNotAcceptCallerSuppliedRecipientOverrides() {
        assertThrows(IllegalArgumentException.class,
            () -> new WorkflowBatchOperationRequest(List.of(10L), WorkflowOperation.URGE, List.of(2L)));
        assertDoesNotThrow(() -> new WorkflowBatchOperationRequest(
            List.of(10L, 11L), WorkflowOperation.URGE, List.of()));
    }
    @Test void copyRequiresAtLeastOneValidatedTarget() {
        assertThrows(IllegalArgumentException.class,
            () -> new WorkflowOperationRequest(10L, WorkflowOperation.COPY, List.of()));
        assertThrows(IllegalArgumentException.class,
            () -> new WorkflowOperationRequest(10L, WorkflowOperation.COPY, List.of(-2L)));
        assertDoesNotThrow(() ->
            new WorkflowOperationRequest(10L, WorkflowOperation.COPY, List.of(22L, 23L)));
    }
    @Test void operationIntentRequiresAssignmentOnlyForApproverActions() {
        assertTrue(WorkflowOperation.COMPLETE.requiresCurrentAssignee());
        assertTrue(WorkflowOperation.REJECT.requiresCurrentAssignee());
        assertTrue(WorkflowOperation.COPY.requiresCurrentAssignee());
        assertFalse(WorkflowOperation.REASSIGN.requiresCurrentAssignee());
        assertFalse(WorkflowOperation.TERMINATE_TASK.requiresCurrentAssignee());
    }
}
