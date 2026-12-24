package com.mom.workflow.governance;

import org.dromara.workflow.domain.bo.BackProcessBo;
import org.dromara.workflow.domain.bo.CompleteTaskBo;
import org.dromara.workflow.domain.bo.FlowCancelBo;
import org.dromara.workflow.domain.bo.FlowInvalidBo;
import org.dromara.workflow.domain.bo.FlowNextNodeBo;
import org.dromara.workflow.domain.bo.FlowTerminationBo;
import org.dromara.workflow.domain.bo.FlowTimerTriggerBo;
import org.dromara.workflow.domain.bo.FlowUrgeTaskBo;
import org.dromara.workflow.domain.bo.FlowVariableBo;
import org.dromara.workflow.domain.bo.StartProcessBo;
import org.dromara.workflow.domain.bo.TaskOperationBo;

import java.util.List;
import java.util.Objects;

/**
 * Typed identifier extraction for the pinned RuoYi-Vue-Plus 6.1.0 workflow DTOs.
 *
 * <p>This class deliberately distinguishes engine resource IDs from business IDs.
 * It does not authorize resources; callers must pass the extracted IDs to
 * {@link WorkflowOwnershipGuard} before invoking an engine/service mutation.</p>
 */
public final class WarmFlowCommandIds {
    private WarmFlowCommandIds() {}

    public enum Resource {
        TASK, INSTANCE, EVENT_WAIT, BUSINESS
    }

    public record Command(Resource resource, List<Long> ids, String businessId) {
        public Command {
            Objects.requireNonNull(resource, "resource");
            ids = ids == null ? List.of() : List.copyOf(ids);
            if (ids.stream().anyMatch(id -> id == null || id <= 0)) {
                throw new IllegalArgumentException("resource IDs must be positive");
            }
            if (resource == Resource.BUSINESS && (businessId == null || businessId.isBlank())) {
                throw new IllegalArgumentException("businessId must not be blank");
            }
        }
    }

    public static Command task(CompleteTaskBo bo) {
        return one(Resource.TASK, required(bo).getTaskId(), "taskId");
    }

    public static Command task(FlowTerminationBo bo) {
        return one(Resource.TASK, required(bo).taskId(), "taskId");
    }

    public static Command task(TaskOperationBo bo) {
        return one(Resource.TASK, required(bo).getTaskId(), "taskId");
    }

    public static Command task(BackProcessBo bo) {
        return one(Resource.TASK, required(bo).getTaskId(), "taskId");
    }

    public static Command task(FlowNextNodeBo bo) {
        return one(Resource.TASK, required(bo).getTaskId(), "taskId");
    }

    public static Command tasks(FlowUrgeTaskBo bo) {
        List<Long> ids = required(bo).getTaskIdList();
        if (ids == null || ids.isEmpty()) throw new IllegalArgumentException("taskIdList must not be empty");
        return new Command(Resource.TASK, ids, null);
    }

    public static Command instance(FlowVariableBo bo) {
        return one(Resource.INSTANCE, required(bo).instanceId(), "instanceId");
    }

    public static Command instance(FlowInvalidBo bo) {
        return one(Resource.INSTANCE, required(bo).id(), "id");
    }

    public static Command business(FlowCancelBo bo) {
        return new Command(Resource.BUSINESS, List.of(), required(bo).businessId());
    }

    public static Command business(StartProcessBo bo) {
        return new Command(Resource.BUSINESS, List.of(), required(bo).getBusinessId());
    }

    public static Command eventWait(FlowTimerTriggerBo bo) {
        return one(Resource.EVENT_WAIT, required(bo).getWaitId(), "waitId");
    }

    private static Command one(Resource resource, Long id, String name) {
        if (id == null || id <= 0) throw new IllegalArgumentException(name + " must be positive");
        return new Command(resource, List.of(id), null);
    }

    private static <T> T required(T value) {
        return Objects.requireNonNull(value, "workflow command must not be null");
    }
}
