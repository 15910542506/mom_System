package com.mom.manufacturing.api;

import com.mom.manufacturing.persistence.bom.*;
import com.mom.manufacturing.persistence.inventory.InventoryReservationCommand;
import com.mom.manufacturing.persistence.inventory.InventoryBalanceReceipt;
import com.mom.manufacturing.persistence.inventory.InventoryTransactionReceipt;
import com.mom.manufacturing.persistence.inventory.InventoryMovementCommand;
import com.mom.manufacturing.persistence.inventory.InventoryMovementReceipt;
import com.mom.manufacturing.persistence.inventory.InventoryReservationReceipt;
import com.mom.manufacturing.persistence.material.MaterialReceipt;
import com.mom.manufacturing.persistence.material.MasterPage;
import com.mom.manufacturing.persistence.material.WarehouseReceipt;
import com.mom.manufacturing.persistence.routing.RoutingRevisionDraftCommand;
import com.mom.manufacturing.persistence.routing.RoutingRevisionReceipt;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface ManufacturingPersistencePort {
    InventoryReservationReceipt reserve(InventoryReservationCommand command);
    InventoryMovementReceipt postInventoryMovement(InventoryMovementCommand command);
    InventoryBalanceReceipt findInventoryBalance(long tenantId, String materialCode, String warehouseCode);
    List<InventoryTransactionReceipt> findInventoryTransactions(long tenantId, String materialCode, String warehouseCode, LocalDateTime from, LocalDateTime to, int limit);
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
    MasterPage<MaterialReceipt> searchMaterials(long tenantId, String keyword, String type, String status, int pageNum, int pageSize);
    MaterialReceipt createMaterial(long tenantId, String code, String name, String type, String unit, String specification);
    MaterialReceipt updateMaterial(long tenantId, String code, String name, String type, String unit, String specification);
    MaterialReceipt setMaterialStatus(long tenantId, String code, String status);
    WarehouseReceipt findWarehouse(long tenantId, String warehouseCode);
    MasterPage<WarehouseReceipt> searchWarehouses(long tenantId, String keyword, String status, int pageNum, int pageSize);
    WarehouseReceipt createWarehouse(long tenantId, String code, String name, Long organizationId);
    WarehouseReceipt updateWarehouse(long tenantId, String code, String name, Long organizationId);
    WarehouseReceipt setWarehouseStatus(long tenantId, String code, String status);
}
