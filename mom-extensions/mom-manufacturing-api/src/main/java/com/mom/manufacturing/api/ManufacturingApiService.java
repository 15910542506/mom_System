package com.mom.manufacturing.api;

import com.mom.manufacturing.persistence.bom.*;
import com.mom.manufacturing.persistence.inventory.*;
import com.mom.manufacturing.persistence.material.MaterialReceipt;
import com.mom.manufacturing.persistence.material.MasterPage;
import com.mom.manufacturing.persistence.material.WarehouseReceipt;
import com.mom.manufacturing.persistence.routing.*;
import com.mom.manufacturing.persistence.production.*;
import com.mom.manufacturing.persistence.mrp.MrpPlanningReceipt;
import com.mom.manufacturing.persistence.quality.*;
import com.mom.manufacturing.persistence.sales.JdbcSalesShipmentService;
import com.mom.manufacturing.persistence.sales.SalesShipmentCommand;
import com.mom.platform.security.TenantContext;
import com.mom.platform.security.TenantIdentity;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public final class ManufacturingApiService {
    private final ManufacturingPersistencePort persistence;
    private final ManufacturingPermissionChecker permissions;

    public ManufacturingApiService(ManufacturingPersistencePort persistence, ManufacturingPermissionChecker permissions) {
        this.persistence = Objects.requireNonNull(persistence, "persistence");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
    }

    public InventoryReservationReceipt reserve(ReserveRequest request) {
        TenantIdentity actor = authorized("mom:inventory:reservation:add");
        return persistence.reserve(new InventoryReservationCommand(actor.tenantId(), request.reservationNo(), request.lineNo(),
                request.sourceDocumentType(), request.sourceDocumentNo(), request.materialCode(), request.warehouseCode(), request.quantity()));
    }
    public InventoryBalanceReceipt findInventoryBalance(String materialCode, String warehouseCode) {
        TenantIdentity actor = authorized("mom:inventory:balance:query");
        return persistence.findInventoryBalance(actor.tenantId(), materialCode, warehouseCode);
    }
    public List<InventoryTransactionReceipt> findInventoryTransactions(String materialCode, String warehouseCode,
            LocalDateTime from, LocalDateTime to, int limit) {
        TenantIdentity actor = authorized("mom:inventory:transaction:query");
        return persistence.findInventoryTransactions(actor.tenantId(), materialCode, warehouseCode, from, to, limit);
    }
    public InventoryMovementReceipt postInventoryMovement(InventoryMovementRequest request) {
        TenantIdentity actor = authorized(movementPermission(request.type()));
        return persistence.postInventoryMovement(new InventoryMovementCommand(actor.tenantId(), request.transactionNo(),
                request.idempotencyKey(), request.materialCode(), request.warehouseCode(), request.type(),
                request.quantityDelta(), request.sourceDocumentType(), request.sourceDocumentNo(), actor.userId(), request.remark(), request.lotNo()));
    }
    private String movementPermission(InventoryMovementCommand.Type type) {
        return switch (type) {
            case RECEIPT -> "mom:inventory:receipt:add";
            case ISSUE -> "mom:inventory:issue:add";
            case RETURN -> "mom:inventory:return:add";
            case ADJUSTMENT -> "mom:inventory:adjustment:add";
        };
    }
    public InventoryReservationReceipt releaseReservation(String no, int line) {
        TenantIdentity actor = authorized("mom:inventory:reservation:release");
        return persistence.releaseReservation(actor.tenantId(), no, line);
    }
    public InventoryReservationReceipt consumeReservation(String no, int line) {
        TenantIdentity actor = authorized("mom:inventory:reservation:consume");
        return persistence.consumeReservation(actor.tenantId(), no, line, actor.userId());
    }
    public RoutingRevisionReceipt createRoutingDraft(RoutingDraftRequest request) {
        TenantIdentity actor = authorized("mom:routing:add");
        List<RoutingOperationCommand> operations = request.operations().stream()
                .map(op -> new RoutingOperationCommand(op.operationNo(), op.operationCode(), op.operationName(),
                        op.workCenterCode(), op.standardSetupMinutes(), op.standardRunMinutes(), op.outsource())).toList();
        return persistence.createRoutingDraft(new RoutingRevisionDraftCommand(actor.tenantId(), request.routingCode(),
                request.parentMaterialCode(), request.revisionNo(), request.effectiveFrom(), request.effectiveTo(), operations));
    }
    public RoutingRevisionReceipt releaseRouting(long id) {
        TenantIdentity actor = authorized("mom:routing:release");
        return persistence.releaseRouting(actor.tenantId(), id);
    }
    public List<RoutingRevisionReceipt> findEffectiveRoutings(String code, LocalDate date) {
        TenantIdentity actor = authorized("mom:routing:query");
        return persistence.findEffectiveRoutings(actor.tenantId(), code, date);
    }
    public BomRevisionReceipt createBomDraft(BomDraftRequest request) {
        TenantIdentity actor = authorized("mom:bom:add");
        List<BomLineCommand> lines = request.lines().stream().map(line -> new BomLineCommand(line.lineNo(),
                line.componentMaterialCode(), line.requiredQuantity(), line.unitCode(), line.scrapRate(), line.issuePolicy())).toList();
        return persistence.createBomDraft(new BomRevisionDraftCommand(actor.tenantId(), request.bomCode(),
                request.parentMaterialCode(), request.revisionNo(), request.effectiveFrom(), request.effectiveTo(),
                request.changeReason(), lines));
    }
    public List<BomRevisionReceipt> findEffectiveBoms(String parentMaterialCode, LocalDate productionDate) {
        TenantIdentity actor = authorized("mom:bom:query");
        return persistence.findEffectiveBoms(actor.tenantId(), parentMaterialCode, productionDate);
    }
    public BomRevisionReceipt releaseBom(long id) {
        TenantIdentity actor = authorized("mom:bom:release");
        return persistence.releaseBom(actor.tenantId(), id, actor.userId());
    }
    public BomSubstituteReceipt createBomSubstituteDraft(BomSubstituteDraftRequest request) {
        TenantIdentity actor = authorized("mom:bom:substitute:add");
        return persistence.createBomSubstituteDraft(new BomSubstituteCommand(actor.tenantId(), request.bomLineId(),
                request.substituteMaterialCode(), request.priorityNo(), request.conversionRatio(),
                request.effectiveFrom(), request.effectiveTo()));
    }
    public BomSubstituteReceipt releaseBomSubstitute(long id) {
        TenantIdentity actor = authorized("mom:bom:substitute:release");
        return persistence.releaseBomSubstitute(actor.tenantId(), id);
    }
    public List<BomSubstituteReceipt> findEffectiveBomSubstitutes(long lineId, LocalDate date) {
        TenantIdentity actor = authorized("mom:bom:substitute:query");
        return persistence.findEffectiveBomSubstitutes(actor.tenantId(), lineId, date);
    }
    public MasterPage<MaterialReceipt> searchMaterials(String keyword, String type, String status, int pageNum, int pageSize) {
        TenantIdentity actor = authorized("mom:material:query");
        return persistence.searchMaterials(actor.tenantId(), keyword, type, status, pageNum, pageSize);
    }
    public MasterPage<WarehouseReceipt> searchWarehouses(String keyword, String status, int pageNum, int pageSize) {
        TenantIdentity actor = authorized("mom:warehouse:query");
        return persistence.searchWarehouses(actor.tenantId(), keyword, status, pageNum, pageSize);
    }
    public MaterialReceipt findMaterial(String materialCode) {
        TenantIdentity actor = authorized("mom:material:query");
        return persistence.findMaterial(actor.tenantId(), materialCode);
    }
    public WarehouseReceipt findWarehouse(String warehouseCode) {
        TenantIdentity actor = authorized("mom:warehouse:query");
        return persistence.findWarehouse(actor.tenantId(), warehouseCode);
    }
    public MaterialReceipt createMaterial(MaterialCreateRequest request) {
        TenantIdentity actor = authorized("mom:material:add");
        return persistence.createMaterial(actor.tenantId(), request.materialCode(), request.materialName(),
                request.materialType(), request.baseUnit(), request.specification());
    }
    public MaterialReceipt updateMaterial(String code, MaterialUpdateRequest request) {
        TenantIdentity actor = authorized("mom:material:edit");
        return persistence.updateMaterial(actor.tenantId(), code, request.materialName(),
                request.materialType(), request.baseUnit(), request.specification());
    }
    public MaterialReceipt setMaterialStatus(String code, StatusRequest request) {
        TenantIdentity actor = authorized("mom:material:status");
        return persistence.setMaterialStatus(actor.tenantId(), code, request.status());
    }
    public WarehouseReceipt createWarehouse(WarehouseCreateRequest request) {
        TenantIdentity actor = authorized("mom:warehouse:add");
        return persistence.createWarehouse(actor.tenantId(), request.warehouseCode(), request.warehouseName(), request.organizationId());
    }
    public WarehouseReceipt updateWarehouse(String code, WarehouseUpdateRequest request) {
        TenantIdentity actor = authorized("mom:warehouse:edit");
        return persistence.updateWarehouse(actor.tenantId(), code, request.warehouseName(), request.organizationId());
    }
    public WarehouseReceipt setWarehouseStatus(String code, StatusRequest request) {
        TenantIdentity actor = authorized("mom:warehouse:status");
        return persistence.setWarehouseStatus(actor.tenantId(), code, request.status());
    }

    public List<QualityPlanReceipt> searchQualityPlans(String keyword,String status,int limit) {
        TenantIdentity a=authorized("mom:quality:plan:query");
        return persistence.searchQualityPlans(a.tenantId(),keyword,status,limit);
    }
    public QualityPlanReceipt createQualityPlanDraft(QualityPlanDraftRequest r) {
        TenantIdentity a=authorized("mom:quality:plan:add");
        List<QualityPlanCommand.Characteristic> chars=r.characteristics().stream().map(x->
            new QualityPlanCommand.Characteristic(x.code(),x.name(),x.type(),x.unitCode(),x.lowerSpec(),
                x.upperSpec(),x.sampleSize(),x.acceptanceNumber(),x.sequenceNo(),x.inspectionMethod(),x.required(),x.remark())).toList();
        return persistence.createQualityPlanDraft(new QualityPlanCommand(a.tenantId(),r.planCode(),r.planName(),
            r.materialCode(),r.inspectionType(),r.revisionNo(),r.effectiveFrom(),r.effectiveTo(),
            r.samplingMethod(),r.remark(),chars));
    }
    public QualityPlanReceipt releaseQualityPlan(long planId) {
        TenantIdentity a=authorized("mom:quality:plan:release");
        return persistence.releaseQualityPlan(a.tenantId(),planId);
    }

    public InspectionLotReceipt createInspectionLot(InspectionLotRequest r) {
        TenantIdentity a=authorized("mom:quality:lot:add");
        return persistence.createInspectionLot(new InspectionLotCommand(a.tenantId(),r.lotNo(),r.qualityPlanId(),
            r.inspectionType(),r.sourceDocumentType(),r.sourceDocumentNo(),r.sourceDocumentLineId(),r.materialCode(),
            r.warehouseCode(),r.batchNo(),r.inspectionQuantity(),a.userId(),r.remark()));
    }
    public InspectionLotReceipt findInspectionLot(String lotNo) {
        TenantIdentity a=authorized("mom:quality:lot:query");return persistence.findInspectionLot(a.tenantId(),lotNo);
    }
    public InspectionLotReceipt recordInspectionResult(String lotNo,InspectionResultRequest r) {
        TenantIdentity a=authorized("mom:quality:result:add");
        return persistence.recordInspectionResult(new InspectionResultCommand(a.tenantId(),lotNo,r.characteristicCode(),
            r.sampleNo(),r.measuredValue(),r.attributeResult(),a.userId(),r.inspectedAt(),r.remark()));
    }
    public NonconformanceReceipt changeNonconformanceDisposition(String ncrNo,DispositionRequest r) {
        TenantIdentity a=authorized("mom:quality:ncr:disposition");
        return persistence.changeNonconformanceDisposition(a.tenantId(),ncrNo,r.disposition(),a.userId(),r.reason());
    }
    public NonconformanceReceipt closeNonconformance(String ncrNo) {
        TenantIdentity a=authorized("mom:quality:ncr:close");return persistence.closeNonconformance(a.tenantId(),ncrNo,a.userId());
    }
    public NonconformanceReceipt findNonconformance(String ncrNo) {
        TenantIdentity a=authorized("mom:quality:ncr:query");return persistence.findNonconformance(a.tenantId(),ncrNo);
    }

    public MrpPlanningReceipt calculateMrp(MrpCalculationRequest request) {
        TenantIdentity actor=authorized("mom:mrp:calculate");
        return persistence.calculateMrp(actor.tenantId(),request.parentMaterialCode(),request.productionQuantity(),
            request.productionDate(),request.scale());
    }

    public ProductionOrderReceipt createProductionOrder(ProductionOrderRequest r) {
        TenantIdentity a=authorized("mom:production-order:add");
        return persistence.createProductionOrder(new ProductionOrderCommand(a.tenantId(),r.productionOrderNo(),r.salesOrderId(),
            r.salesOrderLineId(),r.productMaterialCode(),r.plannedQuantity(),r.plannedStartDate(),r.dueDate(),
            r.bomId(),r.routingId(),r.lotNo(),r.priorityNo(),r.remark()));
    }
    public ProductionOrderReceipt releaseProductionOrder(String no) {
        TenantIdentity a=authorized("mom:production-order:release");
        return persistence.releaseProductionOrder(a.tenantId(),no,a.userId());
    }
    public ProductionOrderReceipt findProductionOrder(String no) {
        TenantIdentity a=authorized("mom:production-order:query");return persistence.findProductionOrder(a.tenantId(),no);
    }
    public MasterPage<ProductionOrderReceipt> searchProductionOrders(String keyword,String status,int pageNum,int pageSize) {
        TenantIdentity a=authorized("mom:production-order:query");return persistence.searchProductionOrders(a.tenantId(),keyword,status,pageNum,pageSize);
    }
    public WorkOrderReceipt createWorkOrder(WorkOrderRequest r) {
        TenantIdentity a=authorized("mom:work-order:add");
        return persistence.createWorkOrder(a.tenantId(),r.productionOrderNo(),r.workOrderNo(),r.plannedQuantity(),r.lotNo(),r.assignedTeamCode(),r.remark());
    }
    public WorkOrderReceipt releaseWorkOrder(String no) {
        TenantIdentity a=authorized("mom:work-order:release");return persistence.releaseWorkOrder(a.tenantId(),no);
    }
    public WorkOrderReceipt findWorkOrder(String no) {
        TenantIdentity a=authorized("mom:work-order:query");return persistence.findWorkOrder(a.tenantId(),no);
    }
    public MasterPage<WorkOrderReceipt> searchWorkOrders(String keyword,String status,String productionOrderNo,int pageNum,int pageSize) {
        TenantIdentity a=authorized("mom:work-order:query");
        return persistence.searchWorkOrders(a.tenantId(),keyword,status,productionOrderNo,pageNum,pageSize);
    }
    public void dispatchOperation(String no,int operationNo) {
        TenantIdentity a=authorized("mom:work-order:dispatch");persistence.dispatchOperation(a.tenantId(),no,operationNo,a.userId());
    }
    public WorkReportReceipt reportWork(WorkReportRequest r) {
        TenantIdentity a=authorized("mom:work-report:add");
        return persistence.reportWork(new WorkReportCommand(a.tenantId(),r.reportNo(),r.idempotencyKey(),r.workOrderNo(),
            r.operationNo(),r.goodQuantity(),r.scrapQuantity(),a.userId(),r.shiftCode(),r.reportedAt(),r.remark()));
    }

    public List<WorkReportReceipt> findWorkReports(String workOrderNo,Integer operationNo,int limit) {
        TenantIdentity a=authorized("mom:work-report:query");
        return persistence.findWorkReports(a.tenantId(),workOrderNo,operationNo,limit);
    }
    public WorkOrderProgressReceipt findWorkOrderProgress(String workOrderNo) {
        TenantIdentity a=authorized("mom:work-order:query");
        return persistence.findWorkOrderProgress(a.tenantId(),workOrderNo);
    }

    public List<ProductionTraceEventReceipt> findProductionTrace(String workOrderNo,int limit) {
        TenantIdentity a=authorized("mom:production-trace:query");
        return persistence.findProductionTrace(a.tenantId(),workOrderNo,limit);
    }

    public JdbcWorkOrderMaterialService.RequestReceipt createWorkOrderMaterialRequest(WorkOrderMaterialRequest request) {
        TenantIdentity a=authorized("mom:work-order-material:add");
        List<WorkOrderMaterialRequestCommand.Line> lines=request.lines().stream()
            .map(line->new WorkOrderMaterialRequestCommand.Line(line.lineNo(),line.materialCode(),line.warehouseCode(),
                line.lotNo(),line.quantity(),line.remark())).toList();
        return persistence.createWorkOrderMaterialRequest(new WorkOrderMaterialRequestCommand(a.tenantId(),
            request.requestNo(),request.requestType(),request.workOrderNo(),request.operationNo(),a.userId(),lines,request.remark()));
    }
    public JdbcWorkOrderMaterialService.RequestReceipt approveWorkOrderSupplement(String requestNo,SupplementApprovalRequest request) {
        TenantIdentity a=authorized("mom:work-order-material:supplement:approve");
        return persistence.approveWorkOrderSupplement(a.tenantId(),requestNo,a.userId(),request.reason());
    }
    public JdbcWorkOrderMaterialService.RequestReceipt postWorkOrderMaterialRequest(String requestNo) {
        TenantIdentity a=authorized("mom:work-order-material:post");
        return persistence.postWorkOrderMaterialRequest(a.tenantId(),requestNo,a.userId());
    }
    public JdbcWipTransferService.WipTransferReceipt postWipTransfer(WipTransferRequest request) {
        TenantIdentity a=authorized("mom:wip:transfer");
        return persistence.postWipTransfer(new WipTransferCommand(a.tenantId(),request.transferNo(),request.idempotencyKey(),
            request.workOrderNo(),request.fromOperationNo(),request.toOperationNo(),request.quantity(),a.userId(),request.remark()));
    }
    public JdbcFinishedGoodsReceiptService.FinishedGoodsReceiptReceipt postFinishedGoodsReceipt(FinishedGoodsReceiptRequest request) {
        TenantIdentity a=authorized("mom:finished-goods:receipt:add");
        return persistence.postFinishedGoodsReceipt(new FinishedGoodsReceiptCommand(a.tenantId(),request.receiptNo(),
            request.idempotencyKey(),request.workOrderNo(),request.warehouseCode(),request.lotNo(),request.quantity(),
            a.userId(),request.receivedAt(),request.remark()));
    }
    public JdbcSalesShipmentService.SalesShipmentReceipt postSalesShipment(SalesShipmentRequest request) {
        TenantIdentity a=authorized("mom:sales-shipment:add");
        List<SalesShipmentCommand.Line> lines=request.lines().stream().map(line ->
            new SalesShipmentCommand.Line(line.lineNo(),line.salesOrderLineId(),line.warehouseCode(),line.lotNo(),
                line.quantity(),line.remark())).toList();
        return persistence.postSalesShipment(new SalesShipmentCommand(a.tenantId(),request.shipmentNo(),
            request.idempotencyKey(),request.salesOrderNo(),request.shippedAt(),a.userId(),request.remark(),lines));
    }

    public com.mom.manufacturing.persistence.sales.SalesOrderReceipt createSalesOrderDraft(SalesOrderDraftRequest request) {
        TenantIdentity actor=authorized("mom:sales-order:add");
        List<com.mom.manufacturing.persistence.sales.SalesOrderDraftCommand.Line> lines=request.lines().stream()
            .map(line->new com.mom.manufacturing.persistence.sales.SalesOrderDraftCommand.Line(line.materialCode(),line.quantity(),line.unitCode(),line.unitPrice(),line.requestedDeliveryDate(),line.remark())).toList();
        return persistence.createSalesOrderDraft(new com.mom.manufacturing.persistence.sales.SalesOrderDraftCommand(actor.tenantId(),request.salesOrderNo(),request.customerCode(),request.orderDate(),request.requestedDeliveryDate(),request.currencyCode(),request.remark(),lines));
    }
    public com.mom.manufacturing.persistence.sales.SalesOrderReceipt confirmSalesOrder(String no) {
        TenantIdentity actor=authorized("mom:sales-order:confirm"); return persistence.confirmSalesOrder(actor.tenantId(),no);
    }
    public com.mom.manufacturing.persistence.sales.SalesOrderReceipt releaseSalesOrder(String no) {
        TenantIdentity actor=authorized("mom:sales-order:release"); return persistence.releaseSalesOrder(actor.tenantId(),no);
    }
    public com.mom.manufacturing.persistence.sales.SalesOrderReceipt cancelSalesOrder(String no) {
        TenantIdentity actor=authorized("mom:sales-order:cancel"); return persistence.cancelSalesOrder(actor.tenantId(),no);
    }
    public com.mom.manufacturing.persistence.sales.SalesOrderReceipt findSalesOrder(String no) {
        TenantIdentity actor=authorized("mom:sales-order:query"); return persistence.findSalesOrder(actor.tenantId(),no);
    }
    public MasterPage<com.mom.manufacturing.persistence.sales.SalesOrderReceipt> searchSalesOrders(String keyword,String status,LocalDate from,LocalDate to,int pageNum,int pageSize) {
        TenantIdentity actor=authorized("mom:sales-order:query"); return persistence.searchSalesOrders(actor.tenantId(),keyword,status,from,to,pageNum,pageSize);
    }

    public com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt createPurchaseOrderDraft(PurchaseOrderDraftRequest request) {
        TenantIdentity actor=authorized("mom:purchase-order:add");
        List<com.mom.manufacturing.persistence.purchasing.PurchaseOrderDraftCommand.Line> lines=request.lines().stream()
                .map(line->new com.mom.manufacturing.persistence.purchasing.PurchaseOrderDraftCommand.Line(
                        line.materialCode(),line.warehouseCode(),line.quantity(),line.unitCode(),line.unitPrice(),
                        line.expectedDate(),line.remark())).toList();
        return persistence.createPurchaseOrderDraft(new com.mom.manufacturing.persistence.purchasing.PurchaseOrderDraftCommand(
                actor.tenantId(),request.purchaseOrderNo(),request.supplierCode(),request.orderDate(),request.expectedDate(),
                request.currencyCode(),request.exchangeRate(),actor.userId(),request.remark(),lines));
    }
    public com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt releasePurchaseOrder(String no) {
        TenantIdentity actor=authorized("mom:purchase-order:release");
        return persistence.releasePurchaseOrder(actor.tenantId(),no,actor.userId());
    }
    public MasterPage<com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt> searchPurchaseOrders(
            String keyword,String status,LocalDate from,LocalDate to,int pageNum,int pageSize) {
        TenantIdentity actor=authorized("mom:purchase-order:query");
        return persistence.searchPurchaseOrders(actor.tenantId(),keyword,status,from,to,pageNum,pageSize);
    }
    public com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt findPurchaseOrder(String no) {
        TenantIdentity actor=authorized("mom:purchase-order:query");
        return persistence.findPurchaseOrder(actor.tenantId(),no);
    }
    public MasterPage<com.mom.manufacturing.persistence.purchasing.PurchaseReceiptReceipt> searchPurchaseReceipts(
            String purchaseOrderNo,String status,java.time.Instant from,java.time.Instant to,int pageNum,int pageSize) {
        TenantIdentity actor=authorized("mom:purchase-receipt:query");
        return persistence.searchPurchaseReceipts(actor.tenantId(),purchaseOrderNo,status,from,to,pageNum,pageSize);
    }
    public com.mom.manufacturing.persistence.purchasing.PurchaseReceiptReceipt postPurchaseReceipt(PurchaseReceiptRequest request) {
        TenantIdentity actor=authorized("mom:purchase-receipt:add");
        List<com.mom.manufacturing.persistence.purchasing.PurchaseReceiptPostCommand.Line> lines=request.lines().stream()
                .map(line->new com.mom.manufacturing.persistence.purchasing.PurchaseReceiptPostCommand.Line(
                        line.purchaseOrderLineId(),line.receivedQuantity(),line.acceptedQuantity(),line.rejectedQuantity(),line.remark())).toList();
        return persistence.postPurchaseReceipt(new com.mom.manufacturing.persistence.purchasing.PurchaseReceiptPostCommand(
                actor.tenantId(),request.receiptNo(),request.idempotencyKey(),request.purchaseOrderNo(),
                request.receivedAt(),actor.userId(),request.remark(),lines));
    }

    public com.mom.manufacturing.persistence.customer.CustomerReceipt findCustomer(String code) {
        TenantIdentity actor=authorized("mom:customer:query");
        return persistence.findCustomer(actor.tenantId(),code);
    }
    public MasterPage<com.mom.manufacturing.persistence.customer.CustomerReceipt> searchCustomers(
            String keyword,String status,int pageNum,int pageSize) {
        TenantIdentity actor=authorized("mom:customer:query");
        return persistence.searchCustomers(actor.tenantId(),keyword,status,pageNum,pageSize);
    }
    public com.mom.manufacturing.persistence.customer.CustomerReceipt createCustomer(CustomerCreateRequest request) {
        TenantIdentity actor=authorized("mom:customer:add");
        return persistence.createCustomer(actor.tenantId(),request.customerCode(),request.customerName(),request.region(),
                request.creditDays(),request.contactName(),request.contactPhone(),request.email(),request.address(),request.remark());
    }
    public com.mom.manufacturing.persistence.customer.CustomerReceipt updateCustomer(String code,CustomerUpdateRequest request) {
        TenantIdentity actor=authorized("mom:customer:edit");
        return persistence.updateCustomer(actor.tenantId(),code,request.customerName(),request.region(),request.creditDays(),
                request.contactName(),request.contactPhone(),request.email(),request.address(),request.remark());
    }
    public com.mom.manufacturing.persistence.customer.CustomerReceipt setCustomerStatus(String code,StatusRequest request) {
        TenantIdentity actor=authorized("mom:customer:status");
        return persistence.setCustomerStatus(actor.tenantId(),code,request.status());
    }

    public com.mom.manufacturing.persistence.supplier.SupplierReceipt findSupplier(String code) {
        TenantIdentity actor=authorized("mom:supplier:query");
        return persistence.findSupplier(actor.tenantId(),code);
    }
    public MasterPage<com.mom.manufacturing.persistence.supplier.SupplierReceipt> searchSuppliers(
            String keyword,String status,int pageNum,int pageSize) {
        TenantIdentity actor=authorized("mom:supplier:query");
        return persistence.searchSuppliers(actor.tenantId(),keyword,status,pageNum,pageSize);
    }
    public com.mom.manufacturing.persistence.supplier.SupplierReceipt createSupplier(SupplierCreateRequest request) {
        TenantIdentity actor=authorized("mom:supplier:add");
        return persistence.createSupplier(actor.tenantId(),request.supplierCode(),request.supplierName(),
                request.contactName(),request.contactPhone(),request.email(),request.address(),
                request.paymentTermsDays(),request.currencyCode(),request.remark());
    }
    public com.mom.manufacturing.persistence.supplier.SupplierReceipt updateSupplier(String code,SupplierUpdateRequest request) {
        TenantIdentity actor=authorized("mom:supplier:edit");
        return persistence.updateSupplier(actor.tenantId(),code,request.supplierName(),request.contactName(),
                request.contactPhone(),request.email(),request.address(),request.paymentTermsDays(),
                request.currencyCode(),request.remark());
    }
    public com.mom.manufacturing.persistence.supplier.SupplierReceipt setSupplierStatus(String code,StatusRequest request) {
        TenantIdentity actor=authorized("mom:supplier:status");
        return persistence.setSupplierStatus(actor.tenantId(),code,request.status());
    }

    private TenantIdentity authorized(String permission) {
        TenantIdentity actor = TenantContext.current().orElseThrow(
                () -> new ManufacturingAccessDeniedException("Authenticated tenant context is required"));
        permissions.requirePermission(permission);
        return actor;
    }

    public record QualityPlanDraftRequest(String planCode,String planName,String materialCode,String inspectionType,
            int revisionNo,LocalDate effectiveFrom,LocalDate effectiveTo,String samplingMethod,String remark,
            List<QualityPlanCharacteristicRequest> characteristics) {
        public QualityPlanDraftRequest { characteristics=List.copyOf(Objects.requireNonNull(characteristics,"characteristics")); }
    }
    public record QualityPlanCharacteristicRequest(String code,String name,String type,String unitCode,
            java.math.BigDecimal lowerSpec,java.math.BigDecimal upperSpec,int sampleSize,int acceptanceNumber,
            int sequenceNo,String inspectionMethod,boolean required,String remark) { }
    public record InspectionLotRequest(String lotNo,long qualityPlanId,String inspectionType,String sourceDocumentType,
            String sourceDocumentNo,long sourceDocumentLineId,String materialCode,String warehouseCode,String batchNo,
            java.math.BigDecimal inspectionQuantity,String remark) { }
    public record InspectionResultRequest(String characteristicCode,int sampleNo,java.math.BigDecimal measuredValue,
            String attributeResult,LocalDateTime inspectedAt,String remark) { }
    public record DispositionRequest(String disposition,String reason) { }
    public record MrpCalculationRequest(String parentMaterialCode,java.math.BigDecimal productionQuantity,
            LocalDate productionDate,int scale) { }
    public record ProductionOrderRequest(String productionOrderNo,long salesOrderId,long salesOrderLineId,String productMaterialCode,
            java.math.BigDecimal plannedQuantity,LocalDate plannedStartDate,LocalDate dueDate,long bomId,long routingId,
            String lotNo,int priorityNo,String remark) { }
    public record WorkOrderRequest(String productionOrderNo,String workOrderNo,java.math.BigDecimal plannedQuantity,
            String lotNo,String assignedTeamCode,String remark) { }
    public record WorkReportRequest(String reportNo,String idempotencyKey,String workOrderNo,int operationNo,
            java.math.BigDecimal goodQuantity,java.math.BigDecimal scrapQuantity,String shiftCode,
            LocalDateTime reportedAt,String remark) { }
    public record SalesOrderDraftRequest(String salesOrderNo,String customerCode,LocalDate orderDate,LocalDate requestedDeliveryDate,String currencyCode,String remark,List<SalesOrderLineRequest> lines) {
        public SalesOrderDraftRequest { lines=List.copyOf(Objects.requireNonNull(lines,"lines")); }
    }
    public record SalesOrderLineRequest(String materialCode,java.math.BigDecimal quantity,String unitCode,java.math.BigDecimal unitPrice,LocalDate requestedDeliveryDate,String remark) { }
    public record CustomerCreateRequest(String customerCode,String customerName,String region,int creditDays,
            String contactName,String contactPhone,String email,String address,String remark) { }
    public record CustomerUpdateRequest(String customerName,String region,int creditDays,
            String contactName,String contactPhone,String email,String address,String remark) { }
    public record SupplierCreateRequest(String supplierCode,String supplierName,String contactName,String contactPhone,
            String email,String address,int paymentTermsDays,String currencyCode,String remark) { }
    public record SupplierUpdateRequest(String supplierName,String contactName,String contactPhone,
            String email,String address,int paymentTermsDays,String currencyCode,String remark) { }
    public record PurchaseOrderDraftRequest(String purchaseOrderNo,String supplierCode,LocalDate orderDate,
            LocalDate expectedDate,String currencyCode,java.math.BigDecimal exchangeRate,String remark,
            List<PurchaseOrderLineRequest> lines) {
        public PurchaseOrderDraftRequest { lines=List.copyOf(Objects.requireNonNull(lines,"lines")); }
    }
    public record PurchaseOrderLineRequest(String materialCode,String warehouseCode,java.math.BigDecimal quantity,
            String unitCode,java.math.BigDecimal unitPrice,LocalDate expectedDate,String remark) { }
    public record PurchaseReceiptRequest(String receiptNo,String idempotencyKey,String purchaseOrderNo,
            java.time.Instant receivedAt,String remark,List<PurchaseReceiptLineRequest> lines) {
        public PurchaseReceiptRequest { lines=List.copyOf(Objects.requireNonNull(lines,"lines")); }
    }
    public record PurchaseReceiptLineRequest(long purchaseOrderLineId,java.math.BigDecimal receivedQuantity,
            java.math.BigDecimal acceptedQuantity,java.math.BigDecimal rejectedQuantity,String remark) { }
    public record MaterialCreateRequest(String materialCode, String materialName, String materialType, String baseUnit, String specification) { }
    public record MaterialUpdateRequest(String materialName, String materialType, String baseUnit, String specification) { }
    public record WarehouseCreateRequest(String warehouseCode, String warehouseName, Long organizationId) { }
    public record WarehouseUpdateRequest(String warehouseName, Long organizationId) { }
    public record StatusRequest(String status) { }
    public record InventoryMovementRequest(String transactionNo, String idempotencyKey, String materialCode,
            String warehouseCode, InventoryMovementCommand.Type type, java.math.BigDecimal quantityDelta,
            String sourceDocumentType, String sourceDocumentNo, String remark, String lotNo) {
        public InventoryMovementRequest(String transactionNo,String idempotencyKey,String materialCode,
                String warehouseCode,InventoryMovementCommand.Type type,java.math.BigDecimal quantityDelta,
                String sourceDocumentType,String sourceDocumentNo,String remark) {
            this(transactionNo,idempotencyKey,materialCode,warehouseCode,type,quantityDelta,sourceDocumentType,sourceDocumentNo,remark,null);
        }
    }
    public record ReserveRequest(String reservationNo, int lineNo, String sourceDocumentType, String sourceDocumentNo,
                                 String materialCode, String warehouseCode, java.math.BigDecimal quantity) { }
    public record RoutingDraftRequest(String routingCode, String parentMaterialCode, int revisionNo, LocalDate effectiveFrom,
                                      LocalDate effectiveTo, List<RoutingOperationRequest> operations) {
        public RoutingDraftRequest { operations = List.copyOf(Objects.requireNonNull(operations, "operations")); }
    }
    public record RoutingOperationRequest(int operationNo, String operationCode, String operationName, String workCenterCode,
                                          java.math.BigDecimal standardSetupMinutes, java.math.BigDecimal standardRunMinutes, boolean outsource) { }
    public record BomDraftRequest(String bomCode, String parentMaterialCode, int revisionNo, LocalDate effectiveFrom,
                                  LocalDate effectiveTo, String changeReason, List<BomLineRequest> lines) {
        public BomDraftRequest { lines = List.copyOf(Objects.requireNonNull(lines, "lines")); }
    }
    public record BomLineRequest(int lineNo, String componentMaterialCode, java.math.BigDecimal requiredQuantity,
                                 String unitCode, java.math.BigDecimal scrapRate, String issuePolicy) { }
    public record BomSubstituteDraftRequest(long bomLineId, String substituteMaterialCode, int priorityNo,
                                            java.math.BigDecimal conversionRatio, LocalDate effectiveFrom, LocalDate effectiveTo) { }
    public record WorkOrderMaterialRequest(String requestNo, WorkOrderMaterialRequestCommand.RequestType requestType,
            String workOrderNo, int operationNo, List<MaterialRequestLine> lines, String remark) { }
    public record MaterialRequestLine(int lineNo,String materialCode,String warehouseCode,String lotNo,
            java.math.BigDecimal quantity,String remark) { }
    public record SupplementApprovalRequest(String reason) { }
    public record WipTransferRequest(String transferNo,String idempotencyKey,String workOrderNo,
            int fromOperationNo,int toOperationNo,java.math.BigDecimal quantity,String remark) { }
    public record FinishedGoodsReceiptRequest(String receiptNo,String idempotencyKey,String workOrderNo,
            String warehouseCode,String lotNo,java.math.BigDecimal quantity,java.time.Instant receivedAt,String remark) { }
    public record SalesShipmentRequest(String shipmentNo,String idempotencyKey,String salesOrderNo,
            java.time.Instant shippedAt,String remark,List<SalesShipmentLineRequest> lines) { }
    public record SalesShipmentLineRequest(int lineNo,long salesOrderLineId,String warehouseCode,String lotNo,
            java.math.BigDecimal quantity,String remark) { }
}
