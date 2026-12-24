package com.mom.workflow.governance;

/** Immutable presentation data returned by a read-only workflow preview. */
public record WorkflowPreviewNode(String nodeCode, String nodeName, String permissionFlag) {
    public WorkflowPreviewNode {
        if (nodeCode == null || nodeCode.isBlank()) {
            throw new IllegalArgumentException("nodeCode must not be blank");
        }
        if (nodeName == null || nodeName.isBlank()) {
            throw new IllegalArgumentException("nodeName must not be blank");
        }
    }
}
