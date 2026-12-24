package com.mom.manufacturing.api;

import com.mom.manufacturing.persistence.inventory.InventoryReservationCommand;
import com.mom.manufacturing.persistence.inventory.InventoryReservationReceipt;
import com.mom.manufacturing.persistence.routing.RoutingOperationCommand;
import com.mom.manufacturing.persistence.routing.RoutingRevisionDraftCommand;
import com.mom.manufacturing.persistence.routing.RoutingRevisionReceipt;
import com.mom.platform.security.TenantContext;
import com.mom.platform.security.TenantIdentity;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Authenticated application boundary. Tenant and actor identities are always
 * taken from the server-established TenantContext, never from request DTOs.
 */
public final class ManufacturingApiService {
    private final ManufacturingPersistencePort persistence;
    private final ManufacturingPermissionChecker permissions;

    public ManufacturingApiService(ManufacturingPersistencePort persistence, ManufacturingPermissionChecker permissions) {
        this.persistence = Objects.requireNonNull(persistence, "persistence");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
    }

    public InventoryReservationReceipt reserve(ReserveRequest request) {
        TenantIdentity actor = authorized("mom:inventory:reservation:add");
        return persistence.reserve(new InventoryReservationCommand(actor.tenantId(), request.reservationNo(),
                request.lineNo(), request.sourceDocumentType(), request.sourceDocumentNo(),
                request.materialCode(), request.warehouseCode(), request.quantity()));
    }

    public InventoryReservationReceipt releaseReservation(String reservationNo, int lineNo) {
        TenantIdentity actor = authorized("mom:inventory:reservation:release");
        return persistence.releaseReservation(actor.tenantId(), reservationNo, lineNo);
    }

    public InventoryReservationReceipt consumeReservation(String reservationNo, int lineNo) {
        TenantIdentity actor = authorized("mom:inventory:reservation:consume");
        return persistence.consumeReservation(actor.tenantId(), reservationNo, lineNo, actor.userId());
    }

    public RoutingRevisionReceipt createRoutingDraft(RoutingDraftRequest request) {
        TenantIdentity actor = authorized("mom:routing:add");
        List<RoutingOperationCommand> operations = request.operations().stream()
                .map(op -> new RoutingOperationCommand(op.operationNo(), op.operationCode(), op.operationName(),
                        op.workCenterCode(), op.standardSetupMinutes(), op.standardRunMinutes(), op.outsource()))
                .toList();
        return persistence.createRoutingDraft(new RoutingRevisionDraftCommand(actor.tenantId(),
                request.routingCode(), request.parentMaterialCode(), request.revisionNo(),
                request.effectiveFrom(), request.effectiveTo(), operations));
    }

    public RoutingRevisionReceipt releaseRouting(long routingId) {
        TenantIdentity actor = authorized("mom:routing:release");
        return persistence.releaseRouting(actor.tenantId(), routingId);
    }

    public List<RoutingRevisionReceipt> findEffectiveRoutings(String parentMaterialCode, LocalDate productionDate) {
        TenantIdentity actor = authorized("mom:routing:query");
        return persistence.findEffectiveRoutings(actor.tenantId(), parentMaterialCode, productionDate);
    }

    private TenantIdentity authorized(String permission) {
        TenantIdentity actor = TenantContext.current().orElseThrow(
                () -> new ManufacturingAccessDeniedException("Authenticated tenant context is required"));
        permissions.requirePermission(permission);
        return actor;
    }

    public record ReserveRequest(String reservationNo, int lineNo, String sourceDocumentType,
                                 String sourceDocumentNo, String materialCode, String warehouseCode,
                                 java.math.BigDecimal quantity) { }

    public record RoutingDraftRequest(String routingCode, String parentMaterialCode, int revisionNo,
                                       LocalDate effectiveFrom, LocalDate effectiveTo,
                                       List<RoutingOperationRequest> operations) {
        public RoutingDraftRequest {
            operations = List.copyOf(Objects.requireNonNull(operations, "operations"));
        }
    }

    public record RoutingOperationRequest(int operationNo, String operationCode, String operationName,
                                          String workCenterCode, java.math.BigDecimal standardSetupMinutes,
                                          java.math.BigDecimal standardRunMinutes, boolean outsource) { }
}