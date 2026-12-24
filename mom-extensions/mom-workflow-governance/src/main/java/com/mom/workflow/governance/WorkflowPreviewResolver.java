package com.mom.workflow.governance;

import java.util.List;
import java.util.Map;

/**
 * Host adapter for a read-only Warm-Flow next-node evaluator.
 *
 * <p>Implementations must not call TaskService.addTask, create FlowUser rows,
 * persist history, mutate instances, or publish events. Resolve candidate
 * assignees in memory and return presentation data only.
 */
@FunctionalInterface
public interface WorkflowPreviewResolver {
    List<WorkflowPreviewNode> resolve(long taskId, Map<String, Object> variables);
}
