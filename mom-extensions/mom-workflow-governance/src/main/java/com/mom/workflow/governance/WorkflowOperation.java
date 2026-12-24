package com.mom.workflow.governance;

/** Explicit mutation intents mapped to host-owned tenant-local permissions. */
public enum WorkflowOperation {
    COMPLETE(true, false, false), REJECT(true, false, false),
    DELEGATE(true, true, true), TRANSFER(true, true, true),
    ADD_SIGNER(true, true, true), REMOVE_SIGNER(true, true, true),
    COPY(true, true, true),
    REASSIGN(false, true, true), URGE(false, false, false),
    TERMINATE_TASK(false, false, false), DELETE_INSTANCE(false, false, false);
    private final boolean currentAssigneeRequired;
    private final boolean targetUsersRequired;
    private final boolean targetUsersAllowed;
    WorkflowOperation(boolean currentAssigneeRequired, boolean targetUsersRequired, boolean targetUsersAllowed) {
        this.currentAssigneeRequired=currentAssigneeRequired;
        this.targetUsersRequired=targetUsersRequired;
        this.targetUsersAllowed=targetUsersAllowed;
    }
    public boolean requiresCurrentAssignee(){return currentAssigneeRequired;}
    public boolean requiresTargetUsers(){return targetUsersRequired;}
    public boolean allowsTargetUsers(){return targetUsersAllowed;}
}
