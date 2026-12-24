package com.mom.workflow.governance;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Host-facing service-layer gateway. The host must replace direct mutation calls with these methods. */
public final class WarmFlowTaskMutationGateway {
    private static final Set<WorkflowOperation> TASK_OPERATION_TYPES = Set.of(
        WorkflowOperation.DELEGATE, WorkflowOperation.TRANSFER,
        WorkflowOperation.ADD_SIGNER, WorkflowOperation.REMOVE_SIGNER);
    private final WorkflowMutationBoundary boundary;
    public WarmFlowTaskMutationGateway(WorkflowMutationBoundary boundary) {
        this.boundary=Objects.requireNonNull(boundary, "boundary");
    }
    public void complete(long taskId, String traceId, Runnable mutation) {
        boundary.execute(taskId, WorkflowOperation.COMPLETE, "COMPLETE", traceId, mutation);
    }
    public void reject(long taskId, String traceId, Runnable mutation) {
        boundary.execute(taskId, WorkflowOperation.REJECT, "REJECT", traceId, mutation);
    }
    public void terminate(long taskId, String traceId, Runnable mutation) {
        boundary.execute(taskId, WorkflowOperation.TERMINATE_TASK, "TERMINATE_TASK", traceId, mutation);
    }
    public void taskOperation(long taskId, WorkflowOperation operation, Collection<Long> targetUserIds,
                              String traceId, Runnable mutation) {
        if (!TASK_OPERATION_TYPES.contains(operation)) {
            throw new IllegalArgumentException("Unsupported Warm-Flow task operation: " + operation);
        }
        boundary.execute(taskId, operation, targetUserIds, operation.name(), traceId, mutation);
    }
    /** Copy recipients are checked as active tenant members and against persisted task organization scope. */
    public void copy(long taskId, Collection<Long> targetUserIds, String traceId, Runnable mutation) {
        boundary.execute(taskId, WorkflowOperation.COPY, targetUserIds, "COPY", traceId, mutation);
    }
    public void updateAssignee(Collection<Long> taskIds, long targetUserId, String traceId, Runnable mutation) {
        WorkflowBatchOperationRequest request = new WorkflowBatchOperationRequest(
            taskIds, WorkflowOperation.REASSIGN, List.of(targetUserId));
        boundary.executeBatch(request, "REASSIGN", traceId, mutation);
    }
    public void urge(Collection<Long> taskIds, String traceId, Runnable reminderDispatch) {
        WorkflowBatchOperationRequest request = new WorkflowBatchOperationRequest(
            taskIds, WorkflowOperation.URGE, List.of());
        boundary.executeBatch(request, "URGE", traceId, reminderDispatch);
    }
}
