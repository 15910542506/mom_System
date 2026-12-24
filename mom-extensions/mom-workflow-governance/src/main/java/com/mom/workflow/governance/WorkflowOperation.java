package com.mom.workflow.governance;

/** Explicit mutation intents mapped to host-owned tenant-local permissions. */
public enum WorkflowOperation {
    COMPLETE(true), DELEGATE(true), TRANSFER(true), ADD_SIGNER(true), REMOVE_SIGNER(true),
    URGE(false), DELETE_INSTANCE(false);

    private final boolean currentAssigneeRequired;
    WorkflowOperation(boolean currentAssigneeRequired) { this.currentAssigneeRequired = currentAssigneeRequired; }
    public boolean requiresCurrentAssignee() { return currentAssigneeRequired; }
}
