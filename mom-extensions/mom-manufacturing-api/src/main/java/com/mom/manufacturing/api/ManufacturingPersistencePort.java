package com.mom.manufacturing.api;

import com.mom.manufacturing.persistence.bom.*;
import com.mom.manufacturing.persistence.inventory.InventoryReservationCommand;
import com.mom.manufacturing.persistence.inventory.InventoryMovementCommand;
import com.mom.manufacturing.persistence.inventory.InventoryMovementReceipt;
import com.mom.manufacturing.persistence.inventory.InventoryReservationReceipt;
import com.mom.manufacturing.persistence.material.MaterialReceipt;
import com.mom.manufacturing.persistence.material.WarehouseReceipt;
import com.mom.manufacturing.persistence.routing.RoutingRevisionDraftCommand;
import com.mom.manufacturing.persistence.routing.RoutingRevisionReceipt;
import java.time.LocalDate;
import java.util.List;

public interface ManufacturingPersistencePort {
    InventoryReservationReceipt reserve(InventoryReservationCommand command);
    InventoryMovementReceipt postInventoryMovement(InventoryMovementCommand command);
    InventoryReservationReceipt releaseReservation(long tenantId, String reservationNo, int lineNo);
    InventoryReservationReceipt consumeReservation(long tenantId, String reservationNo, int lineNo, long actorUserId);
    RoutingRevisionReceipt createRoutingDraft(RoutingRevisionDraftCommand command);
    RoutingRevisionReceipt releaseRouting(long tenantId, long routingId);
    List<RoutingRevisionReceipt> findEffectiveRoutings(long tenantId, String parentMaterialCode, LocalDate productionDate);
    BomRevisionReceipt createBomDraft(BomRevisionDraftCommand command);
    BomRevisionReceipt releaseBom(long tenantId, long bomId, long actorUserId);
    List<BomRevisionReceipt> findEffectiveBoms(long tenantId, String parentMaterialCode, LocalDate productionDate);
    BomSubstituteReceipt createBomSubstituteDraft(BomSubstituteCommand command);
    BomSubstituteReceipt releaseBomSubstitute(long tenantId, long substituteId);
    List<BomSubstituteReceipt> findEffectiveBomSubstitutes(long tenantId, long bomLineId, LocalDate productionDate);
    MaterialReceipt findMaterial(long tenantId, String materialCode);
    WarehouseReceipt findWarehouse(long tenantId, String warehouseCode);
}
