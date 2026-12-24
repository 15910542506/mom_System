package com.mom.manufacturing.api;

import com.mom.manufacturing.persistence.inventory.InventoryReservationCommand;
import com.mom.manufacturing.persistence.inventory.InventoryReservationReceipt;
import com.mom.manufacturing.persistence.inventory.JdbcInventoryReservationService;
import com.mom.manufacturing.persistence.routing.JdbcRoutingRevisionService;
import com.mom.manufacturing.persistence.routing.RoutingRevisionDraftCommand;
import com.mom.manufacturing.persistence.routing.RoutingRevisionReceipt;

import javax.sql.DataSource;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/** JDBC adapter; the host must supply its durable, collision-safe ID generator. */
public final class JdbcManufacturingPersistenceAdapter implements ManufacturingPersistencePort {
    private final JdbcInventoryReservationService inventory;
    private final JdbcRoutingRevisionService routing;

    public JdbcManufacturingPersistenceAdapter(DataSource dataSource, LongSupplier idSupplier, Clock clock) {
        Objects.requireNonNull(dataSource, "dataSource");
        Objects.requireNonNull(idSupplier, "idSupplier");
        Objects.requireNonNull(clock, "clock");
        inventory = new JdbcInventoryReservationService(dataSource, idSupplier, clock);
        routing = new JdbcRoutingRevisionService(dataSource, idSupplier);
    }

    @Override public InventoryReservationReceipt reserve(InventoryReservationCommand command) {
        return inventory.reserve(command);
    }
    @Override public InventoryReservationReceipt releaseReservation(long tenantId, String no, int line) {
        return inventory.release(tenantId, no, line);
    }
    @Override public InventoryReservationReceipt consumeReservation(long tenantId, String no, int line, long actor) {
        return inventory.consume(tenantId, no, line, actor);
    }
    @Override public RoutingRevisionReceipt createRoutingDraft(RoutingRevisionDraftCommand command) {
        return routing.createDraft(command);
    }
    @Override public RoutingRevisionReceipt releaseRouting(long tenantId, long routingId) {
        return routing.release(tenantId, routingId);
    }
    @Override public List<RoutingRevisionReceipt> findEffectiveRoutings(long tenantId, String code, LocalDate date) {
        return routing.findEffective(tenantId, code, date);
    }
}