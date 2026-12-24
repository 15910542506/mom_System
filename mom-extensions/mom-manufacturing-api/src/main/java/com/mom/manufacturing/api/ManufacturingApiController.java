package com.mom.manufacturing.api;

import com.mom.manufacturing.persistence.bom.BomRevisionReceipt;
import com.mom.manufacturing.persistence.bom.BomSubstituteReceipt;
import com.mom.manufacturing.persistence.inventory.InventoryReservationReceipt;
import com.mom.manufacturing.persistence.inventory.InventoryBalanceReceipt;
import com.mom.manufacturing.persistence.inventory.InventoryTransactionReceipt;
import com.mom.manufacturing.persistence.inventory.InventoryMovementReceipt;
import com.mom.manufacturing.persistence.material.MaterialReceipt;
import com.mom.manufacturing.persistence.material.MasterPage;
import com.mom.manufacturing.persistence.material.WarehouseReceipt;
import com.mom.manufacturing.persistence.routing.RoutingRevisionReceipt;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@Tag(name = "MOM制造模块", description = "离散制造运营管理：采购、库存、生产执行、质量、完工入库与销售发货")
@RequestMapping("/mom/api/v1")
public final class ManufacturingApiController {
    private final ManufacturingApiService service;
    public ManufacturingApiController(ManufacturingApiService service) { this.service = service; }

    @GetMapping("/inventory/balances/{materialCode}/{warehouseCode}")
    public InventoryBalanceReceipt findInventoryBalance(@PathVariable("materialCode") String materialCode,
            @PathVariable("warehouseCode") String warehouseCode) {
        return service.findInventoryBalance(materialCode, warehouseCode);
    }
    @GetMapping("/inventory/transactions")
    public List<InventoryTransactionReceipt> findInventoryTransactions(
            @RequestParam(value = "materialCode", required = false) String materialCode,
            @RequestParam(value = "warehouseCode", required = false) String warehouseCode,
            @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(value = "limit", defaultValue = "50") int limit) {
        return service.findInventoryTransactions(materialCode, warehouseCode, from, to, limit);
    }

    @PostMapping("/inventory/movements")
    public InventoryMovementReceipt postInventoryMovement(@RequestBody ManufacturingApiService.InventoryMovementRequest request) {
        return service.postInventoryMovement(request);
    }
    @PostMapping("/inventory/reservations")
    public InventoryReservationReceipt reserve(@RequestBody ManufacturingApiService.ReserveRequest request) { return service.reserve(request); }
    @PostMapping("/inventory/reservations/{reservationNo}/{lineNo}/release")
    public InventoryReservationReceipt release(@PathVariable("reservationNo") String no, @PathVariable("lineNo") int line) { return service.releaseReservation(no, line); }
    @PostMapping("/inventory/reservations/{reservationNo}/{lineNo}/consume")
    public InventoryReservationReceipt consume(@PathVariable("reservationNo") String no, @PathVariable("lineNo") int line) { return service.consumeReservation(no, line); }

    @PostMapping("/routings/drafts")
    public RoutingRevisionReceipt createRoutingDraft(@RequestBody ManufacturingApiService.RoutingDraftRequest request) { return service.createRoutingDraft(request); }
    @PostMapping("/routings/{routingId}/release")
    public RoutingRevisionReceipt releaseRouting(@PathVariable("routingId") long id) { return service.releaseRouting(id); }
    @GetMapping("/routings/effective")
    public List<RoutingRevisionReceipt> findEffectiveRoutings(@RequestParam("parentMaterialCode") String code,
                                                               @RequestParam("productionDate") LocalDate date) { return service.findEffectiveRoutings(code, date); }

    @PostMapping("/boms/drafts")
    public BomRevisionReceipt createBomDraft(@RequestBody ManufacturingApiService.BomDraftRequest request) { return service.createBomDraft(request); }
    @GetMapping("/boms/effective")
    public List<BomRevisionReceipt> findEffectiveBoms(@RequestParam("parentMaterialCode") String code,
            @RequestParam("productionDate") LocalDate date) { return service.findEffectiveBoms(code, date); }
    @PostMapping("/boms/{bomId}/release")
    public BomRevisionReceipt releaseBom(@PathVariable("bomId") long id) { return service.releaseBom(id); }
    @PostMapping("/boms/substitutes/drafts")
    public BomSubstituteReceipt createBomSubstituteDraft(@RequestBody ManufacturingApiService.BomSubstituteDraftRequest request) { return service.createBomSubstituteDraft(request); }
    @PostMapping("/boms/substitutes/{substituteId}/release")
    public BomSubstituteReceipt releaseBomSubstitute(@PathVariable("substituteId") long id) { return service.releaseBomSubstitute(id); }
    @GetMapping("/boms/lines/{bomLineId}/substitutes/effective")
    public List<BomSubstituteReceipt> findEffectiveBomSubstitutes(@PathVariable("bomLineId") long lineId,
            @RequestParam("productionDate") LocalDate date) { return service.findEffectiveBomSubstitutes(lineId, date); }

    @GetMapping("/quality/plans")
    public List<com.mom.manufacturing.persistence.quality.QualityPlanReceipt> searchQualityPlans(
            @RequestParam(value="keyword",required=false) String keyword,
            @RequestParam(value="status",required=false) String status,
            @RequestParam(value="limit",defaultValue="100") int limit) {
        return service.searchQualityPlans(keyword,status,limit);
    }
    @PostMapping("/quality/plans/drafts")
    public com.mom.manufacturing.persistence.quality.QualityPlanReceipt createQualityPlanDraft(
            @RequestBody ManufacturingApiService.QualityPlanDraftRequest request) {
        return service.createQualityPlanDraft(request);
    }
    @PostMapping("/quality/plans/{planId}/release")
    public com.mom.manufacturing.persistence.quality.QualityPlanReceipt releaseQualityPlan(
            @PathVariable("planId") long planId) { return service.releaseQualityPlan(planId); }

    @PostMapping("/quality/inspection-lots")
    public com.mom.manufacturing.persistence.quality.InspectionLotReceipt createInspectionLot(
            @RequestBody ManufacturingApiService.InspectionLotRequest request) { return service.createInspectionLot(request); }
    @GetMapping("/quality/inspection-lots/{lotNo}")
    public com.mom.manufacturing.persistence.quality.InspectionLotReceipt findInspectionLot(@PathVariable("lotNo") String no) {
        return service.findInspectionLot(no);
    }
    @PostMapping("/quality/inspection-lots/{lotNo}/results")
    public com.mom.manufacturing.persistence.quality.InspectionLotReceipt recordInspectionResult(
            @PathVariable("lotNo") String no,@RequestBody ManufacturingApiService.InspectionResultRequest request) {
        return service.recordInspectionResult(no,request);
    }
    @GetMapping("/quality/nonconformances/{ncrNo}")
    public com.mom.manufacturing.persistence.quality.NonconformanceReceipt findNonconformance(@PathVariable("ncrNo") String no) {
        return service.findNonconformance(no);
    }
    @PostMapping("/quality/nonconformances/{ncrNo}/disposition")
    public com.mom.manufacturing.persistence.quality.NonconformanceReceipt changeNonconformanceDisposition(
            @PathVariable("ncrNo") String no,@RequestBody ManufacturingApiService.DispositionRequest request) {
        return service.changeNonconformanceDisposition(no,request);
    }
    @PostMapping("/quality/nonconformances/{ncrNo}/close")
    public com.mom.manufacturing.persistence.quality.NonconformanceReceipt closeNonconformance(@PathVariable("ncrNo") String no) {
        return service.closeNonconformance(no);
    }

    @PostMapping("/mrp/material-requirements/calculate")
    public com.mom.manufacturing.persistence.mrp.MrpPlanningReceipt calculateMrp(
            @RequestBody ManufacturingApiService.MrpCalculationRequest request) { return service.calculateMrp(request); }

    @GetMapping("/production-orders")
    public MasterPage<com.mom.manufacturing.persistence.production.ProductionOrderReceipt> searchProductionOrders(
            @RequestParam(value="keyword",required=false) String keyword,@RequestParam(value="status",required=false) String status,
            @RequestParam(value="pageNum",defaultValue="1") int pageNum,@RequestParam(value="pageSize",defaultValue="20") int pageSize) {
        return service.searchProductionOrders(keyword,status,pageNum,pageSize);
    }
    @PostMapping("/production-orders")
    public com.mom.manufacturing.persistence.production.ProductionOrderReceipt createProductionOrder(
            @RequestBody ManufacturingApiService.ProductionOrderRequest request) { return service.createProductionOrder(request); }
    @GetMapping("/production-orders/{productionOrderNo}")
    public com.mom.manufacturing.persistence.production.ProductionOrderReceipt findProductionOrder(@PathVariable("productionOrderNo") String no) { return service.findProductionOrder(no); }
    @PostMapping("/production-orders/{productionOrderNo}/release")
    public com.mom.manufacturing.persistence.production.ProductionOrderReceipt releaseProductionOrder(@PathVariable("productionOrderNo") String no) { return service.releaseProductionOrder(no); }
    @GetMapping("/work-orders")
    public MasterPage<com.mom.manufacturing.persistence.production.WorkOrderReceipt> searchWorkOrders(
            @RequestParam(value="keyword",required=false) String keyword,@RequestParam(value="status",required=false) String status,
            @RequestParam(value="productionOrderNo",required=false) String productionOrderNo,
            @RequestParam(value="pageNum",defaultValue="1") int pageNum,@RequestParam(value="pageSize",defaultValue="20") int pageSize) {
        return service.searchWorkOrders(keyword,status,productionOrderNo,pageNum,pageSize);
    }
    @PostMapping("/work-orders")
    public com.mom.manufacturing.persistence.production.WorkOrderReceipt createWorkOrder(@RequestBody ManufacturingApiService.WorkOrderRequest request) { return service.createWorkOrder(request); }
    @GetMapping("/work-orders/{workOrderNo}")
    public com.mom.manufacturing.persistence.production.WorkOrderReceipt findWorkOrder(@PathVariable("workOrderNo") String no) { return service.findWorkOrder(no); }
    @PostMapping("/work-orders/{workOrderNo}/release")
    public com.mom.manufacturing.persistence.production.WorkOrderReceipt releaseWorkOrder(@PathVariable("workOrderNo") String no) { return service.releaseWorkOrder(no); }
    @PostMapping("/work-orders/{workOrderNo}/operations/{operationNo}/dispatch")
    public void dispatchOperation(@PathVariable("workOrderNo") String no,@PathVariable("operationNo") int op) { service.dispatchOperation(no,op); }
    @GetMapping("/work-orders/{workOrderNo}/reports")
    public List<com.mom.manufacturing.persistence.production.WorkReportReceipt> findWorkReports(
            @PathVariable("workOrderNo") String no,
            @RequestParam(value="operationNo",required=false) Integer operationNo,
            @RequestParam(value="limit",defaultValue="50") int limit) {
        return service.findWorkReports(no,operationNo,limit);
    }
    @GetMapping("/work-orders/{workOrderNo}/progress")
    public com.mom.manufacturing.persistence.production.WorkOrderProgressReceipt findWorkOrderProgress(
            @PathVariable("workOrderNo") String no) { return service.findWorkOrderProgress(no); }

    @GetMapping("/production-trace/work-orders/{workOrderNo}")
    public List<com.mom.manufacturing.persistence.production.ProductionTraceEventReceipt> findProductionTrace(
            @PathVariable("workOrderNo") String no,
            @RequestParam(value="limit",defaultValue="50") int limit) {
        return service.findProductionTrace(no,limit);
    }

    @PostMapping("/work-reports")
    public com.mom.manufacturing.persistence.production.WorkReportReceipt reportWork(@RequestBody ManufacturingApiService.WorkReportRequest request) { return service.reportWork(request); }

    @PostMapping("/work-order-material-requests")
    public com.mom.manufacturing.persistence.inventory.JdbcWorkOrderMaterialService.RequestReceipt createWorkOrderMaterialRequest(
            @RequestBody ManufacturingApiService.WorkOrderMaterialRequest request) { return service.createWorkOrderMaterialRequest(request); }
    @PostMapping("/work-order-material-requests/{requestNo}/approve-supplement")
    public com.mom.manufacturing.persistence.inventory.JdbcWorkOrderMaterialService.RequestReceipt approveWorkOrderSupplement(
            @PathVariable("requestNo") String no,@RequestBody ManufacturingApiService.SupplementApprovalRequest request) {
        return service.approveWorkOrderSupplement(no,request);
    }
    @PostMapping("/work-order-material-requests/{requestNo}/post")
    public com.mom.manufacturing.persistence.inventory.JdbcWorkOrderMaterialService.RequestReceipt postWorkOrderMaterialRequest(
            @PathVariable("requestNo") String no) { return service.postWorkOrderMaterialRequest(no); }
    @PostMapping("/wip-transfers")
    public com.mom.manufacturing.persistence.production.JdbcWipTransferService.WipTransferReceipt postWipTransfer(
            @RequestBody ManufacturingApiService.WipTransferRequest request) { return service.postWipTransfer(request); }
    @Operation(summary = "完工入库", description = "仅允许已完工且最终检验合格的工单按合格数量分批入库；库存、批次和入库台账在同一事务提交。")
    @PostMapping("/finished-goods/receipts")
    public com.mom.manufacturing.persistence.production.JdbcFinishedGoodsReceiptService.FinishedGoodsReceiptReceipt postFinishedGoodsReceipt(
            @RequestBody ManufacturingApiService.FinishedGoodsReceiptRequest request) { return service.postFinishedGoodsReceipt(request); }
    @Operation(summary = "销售发货", description = "按已释放销售订单行和成品批次发货；校验未发数量与可用库存，原子更新出库流水和订单发货数量。")
    @PostMapping("/sales-shipments")
    public com.mom.manufacturing.persistence.sales.JdbcSalesShipmentService.SalesShipmentReceipt postSalesShipment(
            @RequestBody ManufacturingApiService.SalesShipmentRequest request) { return service.postSalesShipment(request); }

    @GetMapping("/sales-orders")
    public MasterPage<com.mom.manufacturing.persistence.sales.SalesOrderReceipt> searchSalesOrders(@RequestParam(value="keyword",required=false) String keyword,@RequestParam(value="status",required=false) String status,@RequestParam(value="from",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam(value="to",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,@RequestParam(value="pageNum",defaultValue="1") int pageNum,@RequestParam(value="pageSize",defaultValue="20") int pageSize) {
        return service.searchSalesOrders(keyword,status,from,to,pageNum,pageSize);
    }
    @PostMapping("/sales-orders/drafts")
    public com.mom.manufacturing.persistence.sales.SalesOrderReceipt createSalesOrderDraft(@RequestBody ManufacturingApiService.SalesOrderDraftRequest request) { return service.createSalesOrderDraft(request); }
    @GetMapping("/sales-orders/{salesOrderNo}")
    public com.mom.manufacturing.persistence.sales.SalesOrderReceipt findSalesOrder(@PathVariable("salesOrderNo") String no) { return service.findSalesOrder(no); }
    @PostMapping("/sales-orders/{salesOrderNo}/confirm")
    public com.mom.manufacturing.persistence.sales.SalesOrderReceipt confirmSalesOrder(@PathVariable("salesOrderNo") String no) { return service.confirmSalesOrder(no); }
    @PostMapping("/sales-orders/{salesOrderNo}/release")
    public com.mom.manufacturing.persistence.sales.SalesOrderReceipt releaseSalesOrder(@PathVariable("salesOrderNo") String no) { return service.releaseSalesOrder(no); }
    @PostMapping("/sales-orders/{salesOrderNo}/cancel")
    public com.mom.manufacturing.persistence.sales.SalesOrderReceipt cancelSalesOrder(@PathVariable("salesOrderNo") String no) { return service.cancelSalesOrder(no); }

    @GetMapping("/customers")
    public MasterPage<com.mom.manufacturing.persistence.customer.CustomerReceipt> searchCustomers(
            @RequestParam(value="keyword",required=false) String keyword,
            @RequestParam(value="status",required=false) String status,
            @RequestParam(value="pageNum",defaultValue="1") int pageNum,
            @RequestParam(value="pageSize",defaultValue="20") int pageSize) {
        return service.searchCustomers(keyword,status,pageNum,pageSize);
    }
    @PostMapping("/customers")
    public com.mom.manufacturing.persistence.customer.CustomerReceipt createCustomer(
            @RequestBody ManufacturingApiService.CustomerCreateRequest request) { return service.createCustomer(request); }
    @GetMapping("/customers/{customerCode}")
    public com.mom.manufacturing.persistence.customer.CustomerReceipt findCustomer(@PathVariable("customerCode") String code) {
        return service.findCustomer(code);
    }
    @PutMapping("/customers/{customerCode}")
    public com.mom.manufacturing.persistence.customer.CustomerReceipt updateCustomer(
            @PathVariable("customerCode") String code,@RequestBody ManufacturingApiService.CustomerUpdateRequest request) {
        return service.updateCustomer(code,request);
    }
    @PatchMapping("/customers/{customerCode}/status")
    public com.mom.manufacturing.persistence.customer.CustomerReceipt setCustomerStatus(
            @PathVariable("customerCode") String code,@RequestBody ManufacturingApiService.StatusRequest request) {
        return service.setCustomerStatus(code,request);
    }

    @GetMapping("/suppliers")
    public MasterPage<com.mom.manufacturing.persistence.supplier.SupplierReceipt> searchSuppliers(
            @RequestParam(value="keyword",required=false) String keyword,
            @RequestParam(value="status",required=false) String status,
            @RequestParam(value="pageNum",defaultValue="1") int pageNum,
            @RequestParam(value="pageSize",defaultValue="20") int pageSize) {
        return service.searchSuppliers(keyword,status,pageNum,pageSize);
    }
    @GetMapping("/suppliers/{supplierCode}")
    public com.mom.manufacturing.persistence.supplier.SupplierReceipt findSupplier(
            @PathVariable("supplierCode") String code) { return service.findSupplier(code); }
    @PostMapping("/suppliers")
    public com.mom.manufacturing.persistence.supplier.SupplierReceipt createSupplier(
            @RequestBody ManufacturingApiService.SupplierCreateRequest request) { return service.createSupplier(request); }
    @PutMapping("/suppliers/{supplierCode}")
    public com.mom.manufacturing.persistence.supplier.SupplierReceipt updateSupplier(
            @PathVariable("supplierCode") String code,
            @RequestBody ManufacturingApiService.SupplierUpdateRequest request) { return service.updateSupplier(code,request); }
    @PatchMapping("/suppliers/{supplierCode}/status")
    public com.mom.manufacturing.persistence.supplier.SupplierReceipt setSupplierStatus(
            @PathVariable("supplierCode") String code,
            @RequestBody ManufacturingApiService.StatusRequest request) { return service.setSupplierStatus(code,request); }

    @GetMapping("/purchase-orders")
    public MasterPage<com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt> searchPurchaseOrders(
            @RequestParam(value="keyword",required=false) String keyword,
            @RequestParam(value="status",required=false) String status,
            @RequestParam(value="from",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value="to",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(value="pageNum",defaultValue="1") int pageNum,
            @RequestParam(value="pageSize",defaultValue="20") int pageSize) {
        return service.searchPurchaseOrders(keyword,status,from,to,pageNum,pageSize);
    }

    @PostMapping("/purchase-orders/drafts")
    public com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt createPurchaseOrderDraft(
            @RequestBody ManufacturingApiService.PurchaseOrderDraftRequest request) {
        return service.createPurchaseOrderDraft(request);
    }
    @PostMapping("/purchase-orders/{purchaseOrderNo}/release")
    public com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt releasePurchaseOrder(
            @PathVariable("purchaseOrderNo") String no) { return service.releasePurchaseOrder(no); }
    @GetMapping("/purchase-orders/{purchaseOrderNo}")
    public com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt findPurchaseOrder(
            @PathVariable("purchaseOrderNo") String no) { return service.findPurchaseOrder(no); }
    @GetMapping("/purchase-receipts")
    public MasterPage<com.mom.manufacturing.persistence.purchasing.PurchaseReceiptReceipt> searchPurchaseReceipts(
            @RequestParam(value="purchaseOrderNo",required=false) String purchaseOrderNo,
            @RequestParam(value="status",required=false) String status,
            @RequestParam(value="from",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) java.time.Instant from,
            @RequestParam(value="to",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) java.time.Instant to,
            @RequestParam(value="pageNum",defaultValue="1") int pageNum,
            @RequestParam(value="pageSize",defaultValue="20") int pageSize) {
        return service.searchPurchaseReceipts(purchaseOrderNo,status,from,to,pageNum,pageSize);
    }

    @PostMapping("/purchase-receipts")
    public com.mom.manufacturing.persistence.purchasing.PurchaseReceiptReceipt postPurchaseReceipt(
            @RequestBody ManufacturingApiService.PurchaseReceiptRequest request) {
        return service.postPurchaseReceipt(request);
    }

    @GetMapping("/materials")
    public MasterPage<MaterialReceipt> searchMaterials(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {
        return service.searchMaterials(keyword, type, status, pageNum, pageSize);
    }
    @GetMapping("/warehouses")
    public MasterPage<WarehouseReceipt> searchWarehouses(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {
        return service.searchWarehouses(keyword, status, pageNum, pageSize);
    }

    @PostMapping("/materials")
    public MaterialReceipt createMaterial(@RequestBody ManufacturingApiService.MaterialCreateRequest request) { return service.createMaterial(request); }
    @PutMapping("/materials/{materialCode}")
    public MaterialReceipt updateMaterial(@PathVariable("materialCode") String code,
            @RequestBody ManufacturingApiService.MaterialUpdateRequest request) { return service.updateMaterial(code, request); }
    @PatchMapping("/materials/{materialCode}/status")
    public MaterialReceipt setMaterialStatus(@PathVariable("materialCode") String code,
            @RequestBody ManufacturingApiService.StatusRequest request) { return service.setMaterialStatus(code, request); }
    @PostMapping("/warehouses")
    public WarehouseReceipt createWarehouse(@RequestBody ManufacturingApiService.WarehouseCreateRequest request) { return service.createWarehouse(request); }
    @PutMapping("/warehouses/{warehouseCode}")
    public WarehouseReceipt updateWarehouse(@PathVariable("warehouseCode") String code,
            @RequestBody ManufacturingApiService.WarehouseUpdateRequest request) { return service.updateWarehouse(code, request); }
    @PatchMapping("/warehouses/{warehouseCode}/status")
    public WarehouseReceipt setWarehouseStatus(@PathVariable("warehouseCode") String code,
            @RequestBody ManufacturingApiService.StatusRequest request) { return service.setWarehouseStatus(code, request); }

    @GetMapping("/materials/{materialCode}")
    public MaterialReceipt findMaterial(@PathVariable("materialCode") String materialCode) {
        return service.findMaterial(materialCode);
    }
    @GetMapping("/warehouses/{warehouseCode}")
    public WarehouseReceipt findWarehouse(@PathVariable("warehouseCode") String warehouseCode) {
        return service.findWarehouse(warehouseCode);
    }
}
