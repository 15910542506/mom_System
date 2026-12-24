package com.mom.workflow.governance;

import org.dromara.workflow.domain.bo.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WarmFlowCommandIdsTest {
    @Test void extractsTaskIdsFromPinnedDtoFields() {
        CompleteTaskBo complete = new CompleteTaskBo(); complete.setTaskId(11L);
        TaskOperationBo operation = new TaskOperationBo(); operation.setTaskId(12L);
        BackProcessBo back = new BackProcessBo(); back.setTaskId(13L);
        FlowNextNodeBo next = new FlowNextNodeBo(); next.setTaskId(14L);
        assertEquals(List.of(11L), WarmFlowCommandIds.task(complete).ids());
        assertEquals(List.of(12L), WarmFlowCommandIds.task(operation).ids());
        assertEquals(List.of(13L), WarmFlowCommandIds.task(back).ids());
        assertEquals(List.of(14L), WarmFlowCommandIds.task(next).ids());
        assertEquals(List.of(15L), WarmFlowCommandIds.task(new FlowTerminationBo(15L, "stop")).ids());
    }

    @Test void batchTaskIdsAreCopiedAndValidatedBeforeUse() {
        FlowUrgeTaskBo bo = new FlowUrgeTaskBo(); bo.setTaskIdList(List.of(21L, 22L));
        assertEquals(List.of(21L, 22L), WarmFlowCommandIds.tasks(bo).ids());
        bo.setTaskIdList(List.of(21L, -1L));
        assertThrows(IllegalArgumentException.class, () -> WarmFlowCommandIds.tasks(bo));
        bo.setTaskIdList(List.of());
        assertThrows(IllegalArgumentException.class, () -> WarmFlowCommandIds.tasks(bo));
    }

    @Test void distinguishesBusinessIdsFromEngineInstanceIds() {
        assertEquals(WarmFlowCommandIds.Resource.INSTANCE,
            WarmFlowCommandIds.instance(new FlowVariableBo(31L, "k", "v")).resource());
        assertEquals(WarmFlowCommandIds.Resource.INSTANCE,
            WarmFlowCommandIds.instance(new FlowInvalidBo(32L, "invalid")).resource());
        assertEquals("biz-33", WarmFlowCommandIds.business(new FlowCancelBo("biz-33", "cancel")).businessId());
        StartProcessBo start = new StartProcessBo(); start.setBusinessId("biz-34");
        assertEquals("biz-34", WarmFlowCommandIds.business(start).businessId());
    }

    @Test void eventWaitIdIsNotAnInstanceId() {
        FlowTimerTriggerBo bo = new FlowTimerTriggerBo(); bo.setWaitId(41L);
        assertEquals(WarmFlowCommandIds.Resource.EVENT_WAIT, WarmFlowCommandIds.eventWait(bo).resource());
    }

    @Test void rejectsMissingAndInvalidIds() {
        assertThrows(IllegalArgumentException.class, () -> WarmFlowCommandIds.task(new FlowNextNodeBo()));
        assertThrows(IllegalArgumentException.class, () -> WarmFlowCommandIds.eventWait(new FlowTimerTriggerBo()));
        assertThrows(NullPointerException.class, () -> WarmFlowCommandIds.task((CompleteTaskBo) null));
    }
}
