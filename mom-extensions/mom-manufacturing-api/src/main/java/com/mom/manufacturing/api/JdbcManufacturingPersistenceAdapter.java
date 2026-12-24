package com.mom.manufacturing.api;

import com.mom.manufacturing.persistence.bom.*;
import com.mom.manufacturing.persistence.inventory.*;
import com.mom.manufacturing.persistence.material.*;
import com.mom.manufacturing.persistence.routing.*;
import javax.sql.DataSource;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

public final class JdbcManufacturingPersistenceAdapter implements ManufacturingPersistencePort {
    private final JdbcInventoryReservationService inventory;
    private final JdbcInventoryMovementService movements;
    private final JdbcRoutingRevisionService routing;
    private final JdbcBomRevisionService bom;
    private final JdbcBomSubstituteService substitutes;
    private final JdbcMaterialMasterService materials;
    private final JdbcWarehouseMasterService warehouses;

    public JdbcManufacturingPersistenceAdapter(DataSource dataSource, LongSupplier idSupplier, Clock clock) {
        Objects.requireNonNull(dataSource, "dataSource");
        Objects.requireNonNull(idSupplier, "idSupplier");
        Objects.requireNonNull(clock, "clock");
        inventory = new JdbcInventoryReservationService(dataSource, idSupplier, clock);
        movements = new JdbcInventoryMovementService(dataSource, idSupplier, clock);
        routing = new JdbcRoutingRevisionService(dataSource, idSupplier);
        bom = new JdbcBomRevisionService(dataSource, idSupplier, clock);
        substitutes = new JdbcBomSubstituteService(dataSource, idSupplier);
        materials = new JdbcMaterialMasterService(dataSource);
        warehouses = new JdbcWarehouseMasterService(dataSource);
    }

    @Override public InventoryReservationReceipt reserve(InventoryReservationCommand command) { return inventory.reserve(command); }
    @Override public InventoryMovementReceipt postInventoryMovement(InventoryMovementCommand command) { return movements.post(command); }
    @Override public InventoryReservationReceipt releaseReservation(long tenantId, String no, int line) { return inventory.release(tenantId, no, line); }
    @Override public InventoryReservationReceipt consumeReservation(long tenantId, String no, int line, long actor) { return inventory.consume(tenantId, no, line, actor); }
    @Override public RoutingRevisionReceipt createRoutingDraft(RoutingRevisionDraftCommand command) { return routing.createDraft(command); }
    @Override public RoutingRevisionReceipt releaseRouting(long tenantId, long routingId) { return routing.release(tenantId, routingId); }
    @Override public List<RoutingRevisionReceipt> findEffectiveRoutings(long tenantId, String code, LocalDate date) { return routing.findEffective(tenantId, code, date); }
    @Override public BomRevisionReceipt createBomDraft(BomRevisionDraftCommand command) { return bom.createDraft(command); }
    @Override public BomRevisionReceipt releaseBom(long tenantId, long bomId, long actor) { return bom.release(tenantId, bomId, actor); }
    @Override public List<BomRevisionReceipt> findEffectiveBoms(long tenantId, String code, LocalDate date) { return bom.findEffective(tenantId, code, date); }
    @Override public BomSubstituteReceipt createBomSubstituteDraft(BomSubstituteCommand command) { return substitutes.createDraft(command); }
    @Override public BomSubstituteReceipt releaseBomSubstitute(long tenantId, long id) { return substitutes.release(tenantId, id); }
    @Override public List<BomSubstituteReceipt> findEffectiveBomSubstitutes(long tenantId, long lineId, LocalDate date) {
        return substitutes.findEffective(tenantId, lineId, date);
    }
    @Override public MaterialReceipt findMaterial(long tenantId, String code) { return materials.findByCode(tenantId, code); }
    @Override public WarehouseReceipt findWarehouse(long tenantId, String code) { return warehouses.findByCode(tenantId, code); }
}
