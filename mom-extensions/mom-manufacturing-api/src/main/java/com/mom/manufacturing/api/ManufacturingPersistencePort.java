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
import com.mom.manufacturing.persistence.sales.SalesOrderDraftCommand;
import com.mom.manufacturing.persistence.sales.SalesOrderReceipt;
import com.mom.manufacturing.persistence.production.*;
import com.mom.manufacturing.persistence.mrp.MrpPlanningReceipt;
import com.mom.manufacturing.persistence.quality.*;

import com.mom.manufacturing.persistence.routing.RoutingRevisionReceipt;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface ManufacturingPersistencePort {
    default List<QualityPlanReceipt> searchQualityPlans(long tenantId,String keyword,String status,int limit) {
        throw new UnsupportedOperationException("Quality plans are not configured");
    }
    default QualityPlanReceipt createQualityPlanDraft(QualityPlanCommand command) {
        throw new UnsupportedOperationException("Quality plans are not configured");
    }
    default QualityPlanReceipt releaseQualityPlan(long tenantId,long planId) {
        throw new UnsupportedOperationException("Quality plans are not configured");
    }
    default InspectionLotReceipt createInspectionLot(InspectionLotCommand command) { throw new UnsupportedOperationException("Quality inspection is not configured"); }
    default InspectionLotReceipt findInspectionLot(long tenantId,String lotNo) { throw new UnsupportedOperationException("Quality inspection is not configured"); }
    default InspectionLotReceipt recordInspectionResult(InspectionResultCommand command) { throw new UnsupportedOperationException("Quality inspection is not configured"); }
    default NonconformanceReceipt changeNonconformanceDisposition(long tenantId,String ncrNo,String disposition,long actor,String reason) { throw new UnsupportedOperationException("Quality disposition is not configured"); }
    default NonconformanceReceipt closeNonconformance(long tenantId,String ncrNo,long actor) { throw new UnsupportedOperationException("Quality disposition is not configured"); }
    default NonconformanceReceipt findNonconformance(long tenantId,String ncrNo) { throw new UnsupportedOperationException("Quality disposition is not configured"); }

    default MrpPlanningReceipt calculateMrp(long tenantId,String parentMaterialCode,java.math.BigDecimal quantity,LocalDate productionDate,int scale) {
        throw new UnsupportedOperationException("MRP planning is not configured");
    }
    default ProductionOrderReceipt createProductionOrder(ProductionOrderCommand command) { throw new UnsupportedOperationException("Production orders are not configured"); }
    default ProductionOrderReceipt releaseProductionOrder(long tenantId,String no,long actor) { throw new UnsupportedOperationException("Production orders are not configured"); }
    default ProductionOrderReceipt findProductionOrder(long tenantId,String no) { throw new UnsupportedOperationException("Production orders are not configured"); }
    default MasterPage<ProductionOrderReceipt> searchProductionOrders(long tenantId,String keyword,String status,int pageNum,int pageSize) { throw new UnsupportedOperationException("Production order search is not configured"); }
    default WorkOrderReceipt createWorkOrder(long tenantId,String productionOrderNo,String workOrderNo,java.math.BigDecimal quantity,String lotNo,String team,String remark) { throw new UnsupportedOperationException("Work orders are not configured"); }
    default WorkOrderReceipt releaseWorkOrder(long tenantId,String no) { throw new UnsupportedOperationException("Work orders are not configured"); }
    default WorkOrderReceipt findWorkOrder(long tenantId,String no) { throw new UnsupportedOperationException("Work orders are not configured"); }
    default MasterPage<WorkOrderReceipt> searchWorkOrders(long tenantId,String keyword,String status,String productionOrderNo,int pageNum,int pageSize) { throw new UnsupportedOperationException("Work order search is not configured"); }
    default void dispatchOperation(long tenantId,String workOrderNo,int operationNo,long actorUserId) { throw new UnsupportedOperationException("Work order dispatch is not configured"); }
    default WorkReportReceipt reportWork(WorkReportCommand command) { throw new UnsupportedOperationException("Work reporting is not configured"); }
    default List<WorkReportReceipt> findWorkReports(long tenantId,String workOrderNo,Integer operationNo,int limit) { throw new UnsupportedOperationException("Work report query is not configured"); }
    default WorkOrderProgressReceipt findWorkOrderProgress(long tenantId,String workOrderNo) { throw new UnsupportedOperationException("Work order progress is not configured"); }
    default List<ProductionTraceEventReceipt> findProductionTrace(long tenantId,String workOrderNo,int limit) { throw new UnsupportedOperationException("Production trace query is not configured"); }
    default com.mom.manufacturing.persistence.inventory.JdbcWorkOrderMaterialService.RequestReceipt createWorkOrderMaterialRequest(com.mom.manufacturing.persistence.inventory.WorkOrderMaterialRequestCommand command) { throw new UnsupportedOperationException("Work-order material requests are not configured"); }
    default com.mom.manufacturing.persistence.inventory.JdbcWorkOrderMaterialService.RequestReceipt approveWorkOrderSupplement(long tenantId,String requestNo,long approverId,String reason) { throw new UnsupportedOperationException("Work-order supplement approval is not configured"); }
    default com.mom.manufacturing.persistence.inventory.JdbcWorkOrderMaterialService.RequestReceipt postWorkOrderMaterialRequest(long tenantId,String requestNo,long actorUserId) { throw new UnsupportedOperationException("Work-order material posting is not configured"); }
    default com.mom.manufacturing.persistence.production.JdbcWipTransferService.WipTransferReceipt postWipTransfer(com.mom.manufacturing.persistence.production.WipTransferCommand command) { throw new UnsupportedOperationException("WIP transfer is not configured"); }
    default com.mom.manufacturing.persistence.production.JdbcFinishedGoodsReceiptService.FinishedGoodsReceiptReceipt postFinishedGoodsReceipt(com.mom.manufacturing.persistence.production.FinishedGoodsReceiptCommand command) { throw new UnsupportedOperationException("Finished goods receipt is not configured"); }
    default com.mom.manufacturing.persistence.sales.JdbcSalesShipmentService.SalesShipmentReceipt postSalesShipment(com.mom.manufacturing.persistence.sales.SalesShipmentCommand command) { throw new UnsupportedOperationException("Sales shipment is not configured"); }

    default SalesOrderReceipt createSalesOrderDraft(SalesOrderDraftCommand command) { throw new UnsupportedOperationException("Sales orders are not configured"); }
    default SalesOrderReceipt confirmSalesOrder(long tenantId,String no) { throw new UnsupportedOperationException("Sales orders are not configured"); }
    default SalesOrderReceipt releaseSalesOrder(long tenantId,String no) { throw new UnsupportedOperationException("Sales orders are not configured"); }
    default SalesOrderReceipt cancelSalesOrder(long tenantId,String no) { throw new UnsupportedOperationException("Sales orders are not configured"); }
    default SalesOrderReceipt findSalesOrder(long tenantId,String no) { throw new UnsupportedOperationException("Sales orders are not configured"); }
    default MasterPage<SalesOrderReceipt> searchSalesOrders(long tenantId,String keyword,String status,LocalDate from,LocalDate to,int pageNum,int pageSize) { throw new UnsupportedOperationException("Sales order search is not configured"); }

    default com.mom.manufacturing.persistence.customer.CustomerReceipt findCustomer(long tenantId,String customerCode) {
        throw new UnsupportedOperationException("Customer master is not configured");
    }
    default MasterPage<com.mom.manufacturing.persistence.customer.CustomerReceipt> searchCustomers(
            long tenantId,String keyword,String status,int pageNum,int pageSize) {
        throw new UnsupportedOperationException("Customer master is not configured");
    }
    default com.mom.manufacturing.persistence.customer.CustomerReceipt createCustomer(long tenantId,String code,String name,
            String region,int creditDays,String contactName,String phone,String email,String address,String remark) {
        throw new UnsupportedOperationException("Customer master is not configured");
    }
    default com.mom.manufacturing.persistence.customer.CustomerReceipt updateCustomer(long tenantId,String code,String name,
            String region,int creditDays,String contactName,String phone,String email,String address,String remark) {
        throw new UnsupportedOperationException("Customer master is not configured");
    }
    default com.mom.manufacturing.persistence.customer.CustomerReceipt setCustomerStatus(long tenantId,String code,String status) {
        throw new UnsupportedOperationException("Customer master is not configured");
    }

    default com.mom.manufacturing.persistence.supplier.SupplierReceipt findSupplier(long tenantId,String supplierCode) {
        throw new UnsupportedOperationException("Supplier master is not configured");
    }
    default MasterPage<com.mom.manufacturing.persistence.supplier.SupplierReceipt> searchSuppliers(
            long tenantId,String keyword,String status,int pageNum,int pageSize) {
        throw new UnsupportedOperationException("Supplier master is not configured");
    }
    default com.mom.manufacturing.persistence.supplier.SupplierReceipt createSupplier(
            long tenantId,String code,String name,String contactName,String phone,String email,String address,
            int paymentTermsDays,String currencyCode,String remark) {
        throw new UnsupportedOperationException("Supplier master is not configured");
    }
    default com.mom.manufacturing.persistence.supplier.SupplierReceipt updateSupplier(
            long tenantId,String code,String name,String contactName,String phone,String email,String address,
            int paymentTermsDays,String currencyCode,String remark) {
        throw new UnsupportedOperationException("Supplier master is not configured");
    }
    default com.mom.manufacturing.persistence.supplier.SupplierReceipt setSupplierStatus(
            long tenantId,String code,String status) {
        throw new UnsupportedOperationException("Supplier master is not configured");
    }

    default com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt createPurchaseOrderDraft(
            com.mom.manufacturing.persistence.purchasing.PurchaseOrderDraftCommand command) {
        throw new UnsupportedOperationException("Purchase orders are not configured");
    }
    default com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt releasePurchaseOrder(
            long tenantId,String purchaseOrderNo,long approverUserId) {
        throw new UnsupportedOperationException("Purchase orders are not configured");
    }
    default MasterPage<com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt> searchPurchaseOrders(
            long tenantId,String keyword,String status,java.time.LocalDate from,java.time.LocalDate to,int pageNum,int pageSize) {
        throw new UnsupportedOperationException("Purchase order search is not configured");
    }
    default com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt findPurchaseOrder(
            long tenantId,String purchaseOrderNo) {
        throw new UnsupportedOperationException("Purchase orders are not configured");
    }
    default MasterPage<com.mom.manufacturing.persistence.purchasing.PurchaseReceiptReceipt> searchPurchaseReceipts(
            long tenantId,String purchaseOrderNo,String status,java.time.Instant from,java.time.Instant to,int pageNum,int pageSize) {
        throw new UnsupportedOperationException("Purchase receipt search is not configured");
    }
    default com.mom.manufacturing.persistence.purchasing.PurchaseReceiptReceipt postPurchaseReceipt(
            com.mom.manufacturing.persistence.purchasing.PurchaseReceiptPostCommand command) {
        throw new UnsupportedOperationException("Purchase receiving is not configured");
    }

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
