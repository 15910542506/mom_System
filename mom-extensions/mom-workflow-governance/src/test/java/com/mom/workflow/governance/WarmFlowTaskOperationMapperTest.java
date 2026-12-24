package com.mom.workflow.governance;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class WarmFlowTaskOperationMapperTest {
    @Test void mapsOnlyPinnedUpstreamOperationCodes() {
        assertEquals(WorkflowOperation.DELEGATE, WarmFlowTaskOperationMapper.requireOperation("delegateTask"));
        assertEquals(WorkflowOperation.TRANSFER, WarmFlowTaskOperationMapper.requireOperation("transferTask"));
        assertEquals(WorkflowOperation.ADD_SIGNER, WarmFlowTaskOperationMapper.requireOperation("addSignature"));
        assertEquals(WorkflowOperation.REMOVE_SIGNER, WarmFlowTaskOperationMapper.requireOperation("reductionSignature"));
        assertThrows(IllegalArgumentException.class, () -> WarmFlowTaskOperationMapper.requireOperation("completeTask"));
        assertThrows(IllegalArgumentException.class, () -> WarmFlowTaskOperationMapper.requireOperation("unknown"));
    }
    @Test void parsesEveryTargetIdOrRejectsTheWholeCollection() {
        assertEquals(java.util.Set.of(7L, 8L),
            WarmFlowTaskOperationMapper.requireTargetUserIds(List.of("7", "8")));
        assertThrows(IllegalArgumentException.class,
            () -> WarmFlowTaskOperationMapper.requireTargetUserIds(List.of("7", "bad")));
        assertThrows(IllegalArgumentException.class,
            () -> WarmFlowTaskOperationMapper.requireTargetUserIds(List.of("7", "0")));
        assertThrows(IllegalArgumentException.class,
            () -> WarmFlowTaskOperationMapper.requireTargetUserIds(List.of(" ")));
    }
    @Test void rejectsEmptyTargetLists() {
        assertThrows(IllegalArgumentException.class,
            () -> WarmFlowTaskOperationMapper.requireTargetUserIds(List.of()));
    }
}
