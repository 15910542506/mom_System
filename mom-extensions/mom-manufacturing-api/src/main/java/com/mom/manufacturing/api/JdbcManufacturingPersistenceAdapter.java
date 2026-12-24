package com.mom.manufacturing.api;

import com.mom.manufacturing.persistence.bom.*;
import com.mom.manufacturing.persistence.inventory.*;
import com.mom.manufacturing.persistence.material.*;
import com.mom.manufacturing.persistence.routing.*;
import com.mom.manufacturing.persistence.purchasing.*;
import com.mom.manufacturing.persistence.sales.*;
import com.mom.manufacturing.persistence.production.*;
import com.mom.manufacturing.persistence.mrp.*;
import com.mom.manufacturing.persistence.quality.*;
import javax.sql.DataSource;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

public final class JdbcManufacturingPersistenceAdapter implements ManufacturingPersistencePort {
    private final JdbcInventoryReservationService inventory;
    private final JdbcInventoryMovementService movements;
    private final JdbcInventoryQueryService inventoryQueries;
    private final JdbcWorkOrderMaterialService workOrderMaterials;
    private final JdbcWipTransferService wipTransfers;
    private final JdbcFinishedGoodsReceiptService finishedGoodsReceipts;
    private final JdbcSalesShipmentService salesShipments;
    private final JdbcRoutingRevisionService routing;
    private final JdbcBomRevisionService bom;
    private final JdbcBomSubstituteService substitutes;
    private final JdbcMaterialMasterService materials;
    private final JdbcWarehouseMasterService warehouses;
    private final JdbcPurchaseOrderService purchaseOrders;
    private final JdbcPurchaseReceiptService purchaseReceipts;
    private final JdbcSalesOrderService salesOrders;
    private final JdbcProductionExecutionService production;
    private final JdbcMaterialRequirementsPlanningService mrp;
    private final JdbcQualityInspectionService quality;
    private final com.mom.manufacturing.persistence.supplier.JdbcSupplierMasterService suppliers;
    private final com.mom.manufacturing.persistence.customer.JdbcCustomerMasterService customers;

    public JdbcManufacturingPersistenceAdapter(DataSource dataSource, LongSupplier idSupplier, Clock clock) {
        Objects.requireNonNull(dataSource, "dataSource");
        Objects.requireNonNull(idSupplier, "idSupplier");
        Objects.requireNonNull(clock, "clock");
        inventory = new JdbcInventoryReservationService(dataSource, idSupplier, clock);
        movements = new JdbcInventoryMovementService(dataSource, idSupplier, clock);
        inventoryQueries = new JdbcInventoryQueryService(dataSource);
        workOrderMaterials = new JdbcWorkOrderMaterialService(dataSource, idSupplier, clock);
        wipTransfers = new JdbcWipTransferService(dataSource, idSupplier, clock);
        finishedGoodsReceipts = new JdbcFinishedGoodsReceiptService(dataSource,idSupplier,clock,movements);
        salesShipments = new JdbcSalesShipmentService(dataSource,idSupplier,clock,movements);
        routing = new JdbcRoutingRevisionService(dataSource, idSupplier);
        bom = new JdbcBomRevisionService(dataSource, idSupplier, clock);
        substitutes = new JdbcBomSubstituteService(dataSource, idSupplier);
        materials = new JdbcMaterialMasterService(dataSource, idSupplier);
        warehouses = new JdbcWarehouseMasterService(dataSource, idSupplier);
        purchaseOrders = new JdbcPurchaseOrderService(dataSource, idSupplier, clock);
        purchaseReceipts = new JdbcPurchaseReceiptService(dataSource, idSupplier, clock, movements);
        salesOrders = new JdbcSalesOrderService(dataSource,idSupplier,clock);
        production = new JdbcProductionExecutionService(dataSource,idSupplier,clock);
        mrp = new JdbcMaterialRequirementsPlanningService(dataSource);
        quality = new JdbcQualityInspectionService(dataSource,idSupplier,clock);
        suppliers = new com.mom.manufacturing.persistence.supplier.JdbcSupplierMasterService(dataSource, idSupplier);
        customers = new com.mom.manufacturing.persistence.customer.JdbcCustomerMasterService(dataSource,idSupplier);
    }

    @Override public InventoryReservationReceipt reserve(InventoryReservationCommand command) { return inventory.reserve(command); }
    @Override public List<QualityPlanReceipt> searchQualityPlans(long tenantId,String keyword,String status,int limit) {
        return quality.searchPlans(tenantId,keyword,status,limit);
    }
    @Override public QualityPlanReceipt createQualityPlanDraft(QualityPlanCommand command) {
        return quality.createPlanDraft(command);
    }
    @Override public QualityPlanReceipt releaseQualityPlan(long tenantId,long planId) {
        return quality.releasePlan(tenantId,planId);
    }
    @Override public InspectionLotReceipt createInspectionLot(InspectionLotCommand c) { return quality.createLot(c); }
    @Override public InspectionLotReceipt findInspectionLot(long tenantId,String no) { return quality.findLot(tenantId,no); }
    @Override public InspectionLotReceipt recordInspectionResult(InspectionResultCommand c) { return quality.recordResult(c); }
    @Override public NonconformanceReceipt changeNonconformanceDisposition(long tenantId,String no,String disposition,long actor,String reason) {
        return quality.changeDisposition(tenantId,no,disposition,actor,reason);
    }
    @Override public NonconformanceReceipt closeNonconformance(long tenantId,String no,long actor) { return quality.closeNcr(tenantId,no,actor); }
    @Override public NonconformanceReceipt findNonconformance(long tenantId,String no) { return quality.findNcr(tenantId,no); }

    @Override public MrpPlanningReceipt calculateMrp(long tenantId,String parent,java.math.BigDecimal quantity,LocalDate date,int scale) {
        return mrp.calculate(tenantId,parent,quantity,date,scale);
    }
    @Override public ProductionOrderReceipt createProductionOrder(ProductionOrderCommand c) { return production.createProductionOrder(c); }
    @Override public ProductionOrderReceipt releaseProductionOrder(long tenantId,String no,long actor) { return production.releaseProductionOrder(tenantId,no,actor); }
    @Override public ProductionOrderReceipt findProductionOrder(long tenantId,String no) { return production.findProductionOrder(tenantId,no); }
    @Override public MasterPage<ProductionOrderReceipt> searchProductionOrders(long tenantId,String keyword,String status,int pageNum,int pageSize) { return production.searchProductionOrders(tenantId,keyword,status,pageNum,pageSize); }
    @Override public WorkOrderReceipt createWorkOrder(long tenantId,String po,String no,java.math.BigDecimal qty,String lot,String team,String remark) { return production.createWorkOrder(tenantId,po,no,qty,lot,team,remark); }
    @Override public WorkOrderReceipt releaseWorkOrder(long tenantId,String no) { return production.releaseWorkOrder(tenantId,no); }
    @Override public WorkOrderReceipt findWorkOrder(long tenantId,String no) { return production.findWorkOrder(tenantId,no); }
    @Override public MasterPage<WorkOrderReceipt> searchWorkOrders(long tenantId,String keyword,String status,String productionOrderNo,int pageNum,int pageSize) { return production.searchWorkOrders(tenantId,keyword,status,productionOrderNo,pageNum,pageSize); }
    @Override public void dispatchOperation(long tenantId,String no,int op,long actor) { production.dispatchOperation(tenantId,no,op,actor); }
    @Override public WorkReportReceipt reportWork(WorkReportCommand c) { return production.report(c); }
    @Override public List<WorkReportReceipt> findWorkReports(long tenantId,String no,Integer operationNo,int limit) { return production.findWorkReports(tenantId,no,operationNo,limit); }
    @Override public WorkOrderProgressReceipt findWorkOrderProgress(long tenantId,String no) { return production.findWorkOrderProgress(tenantId,no); }
    @Override public List<ProductionTraceEventReceipt> findProductionTrace(long tenantId,String no,int limit) { return production.findProductionTrace(tenantId,no,limit); }
    @Override public JdbcWorkOrderMaterialService.RequestReceipt createWorkOrderMaterialRequest(WorkOrderMaterialRequestCommand c) { return workOrderMaterials.createDraft(c); }
    @Override public JdbcWorkOrderMaterialService.RequestReceipt approveWorkOrderSupplement(long tenantId,String no,long approver,String reason) { return workOrderMaterials.approveSupplement(tenantId,no,approver,reason); }
    @Override public JdbcWorkOrderMaterialService.RequestReceipt postWorkOrderMaterialRequest(long tenantId,String no,long actor) { return workOrderMaterials.post(tenantId,no,actor); }
    @Override public JdbcWipTransferService.WipTransferReceipt postWipTransfer(WipTransferCommand c) { return wipTransfers.post(c); }
    @Override public JdbcFinishedGoodsReceiptService.FinishedGoodsReceiptReceipt postFinishedGoodsReceipt(FinishedGoodsReceiptCommand c) { return finishedGoodsReceipts.post(c); }
    @Override public JdbcSalesShipmentService.SalesShipmentReceipt postSalesShipment(SalesShipmentCommand c) { return salesShipments.post(c); }

    @Override public SalesOrderReceipt createSalesOrderDraft(SalesOrderDraftCommand command) { return salesOrders.createDraft(command); }
    @Override public SalesOrderReceipt confirmSalesOrder(long tenantId,String no) { return salesOrders.confirm(tenantId,no); }
    @Override public SalesOrderReceipt releaseSalesOrder(long tenantId,String no) { return salesOrders.release(tenantId,no); }
    @Override public SalesOrderReceipt cancelSalesOrder(long tenantId,String no) { return salesOrders.cancel(tenantId,no); }
    @Override public SalesOrderReceipt findSalesOrder(long tenantId,String no) { return salesOrders.find(tenantId,no); }
    @Override public MasterPage<SalesOrderReceipt> searchSalesOrders(long tenantId,String keyword,String status,LocalDate from,LocalDate to,int pageNum,int pageSize) { return salesOrders.search(tenantId,keyword,status,from,to,pageNum,pageSize); }

    @Override public PurchaseOrderReceipt createPurchaseOrderDraft(PurchaseOrderDraftCommand command) { return purchaseOrders.createDraft(command); }
    @Override public PurchaseOrderReceipt releasePurchaseOrder(long tenantId,String no,long approver) { return purchaseOrders.release(tenantId,no,approver); }
    @Override public PurchaseOrderReceipt findPurchaseOrder(long tenantId,String no) { return purchaseOrders.find(tenantId,no); }
    @Override public MasterPage<PurchaseOrderReceipt> searchPurchaseOrders(long tenantId,String keyword,String status,
            LocalDate from,LocalDate to,int pageNum,int pageSize) {
        return purchaseOrders.search(tenantId,keyword,status,from,to,pageNum,pageSize);
    }
    @Override public MasterPage<PurchaseReceiptReceipt> searchPurchaseReceipts(
            long tenantId,String purchaseOrderNo,String status,java.time.Instant from,java.time.Instant to,int pageNum,int pageSize) {
        return purchaseReceipts.search(tenantId,purchaseOrderNo,status,from,to,pageNum,pageSize);
    }
    @Override public PurchaseReceiptReceipt postPurchaseReceipt(PurchaseReceiptPostCommand command) { return purchaseReceipts.post(command); }
    @Override public com.mom.manufacturing.persistence.customer.CustomerReceipt findCustomer(long tenantId,String code) {
        return customers.findByCode(tenantId,code);
    }
    @Override public MasterPage<com.mom.manufacturing.persistence.customer.CustomerReceipt> searchCustomers(
            long tenantId,String keyword,String status,int pageNum,int pageSize) {
        return customers.search(tenantId,keyword,status,pageNum,pageSize);
    }
    @Override public com.mom.manufacturing.persistence.customer.CustomerReceipt createCustomer(long tenantId,String code,
            String name,String region,int creditDays,String contactName,String phone,String email,String address,String remark) {
        return customers.create(tenantId,code,name,region,creditDays,contactName,phone,email,address,remark);
    }
    @Override public com.mom.manufacturing.persistence.customer.CustomerReceipt updateCustomer(long tenantId,String code,
            String name,String region,int creditDays,String contactName,String phone,String email,String address,String remark) {
        return customers.update(tenantId,code,name,region,creditDays,contactName,phone,email,address,remark);
    }
    @Override public com.mom.manufacturing.persistence.customer.CustomerReceipt setCustomerStatus(long tenantId,String code,String status) {
        return customers.setStatus(tenantId,code,status);
    }

    @Override public com.mom.manufacturing.persistence.supplier.SupplierReceipt findSupplier(long tenantId,String code) {
        return suppliers.findByCode(tenantId,code);
    }
    @Override public MasterPage<com.mom.manufacturing.persistence.supplier.SupplierReceipt> searchSuppliers(
            long tenantId,String keyword,String status,int pageNum,int pageSize) {
        return suppliers.search(tenantId,keyword,status,pageNum,pageSize);
    }
    @Override public com.mom.manufacturing.persistence.supplier.SupplierReceipt createSupplier(long tenantId,String code,
            String name,String contactName,String phone,String email,String address,int paymentDays,String currency,String remark) {
        return suppliers.create(tenantId,code,name,contactName,phone,email,address,paymentDays,currency,remark);
    }
    @Override public com.mom.manufacturing.persistence.supplier.SupplierReceipt updateSupplier(long tenantId,String code,
            String name,String contactName,String phone,String email,String address,int paymentDays,String currency,String remark) {
        return suppliers.update(tenantId,code,name,contactName,phone,email,address,paymentDays,currency,remark);
    }
    @Override public com.mom.manufacturing.persistence.supplier.SupplierReceipt setSupplierStatus(long tenantId,String code,String status) {
        return suppliers.setStatus(tenantId,code,status);
    }


    @Override public InventoryMovementReceipt postInventoryMovement(InventoryMovementCommand command) { return movements.post(command); }
    @Override public InventoryBalanceReceipt findInventoryBalance(long tenantId, String materialCode, String warehouseCode) {
        return inventoryQueries.findBalance(tenantId, materialCode, warehouseCode);
    }
    @Override public List<InventoryTransactionReceipt> findInventoryTransactions(long tenantId, String materialCode,
            String warehouseCode, java.time.LocalDateTime from, java.time.LocalDateTime to, int limit) {
        return inventoryQueries.findTransactions(tenantId, materialCode, warehouseCode, from, to, limit);
    }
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
    @Override public MasterPage<MaterialReceipt> searchMaterials(long tenantId, String keyword, String type, String status, int pageNum, int pageSize) {
        return materials.search(tenantId, keyword, type, status, pageNum, pageSize);
    }
    @Override public MaterialReceipt createMaterial(long tenantId, String code, String name, String type, String unit, String spec) {
        return materials.create(tenantId, code, name, type, unit, spec);
    }
    @Override public MaterialReceipt updateMaterial(long tenantId, String code, String name, String type, String unit, String spec) {
        return materials.update(tenantId, code, name, type, unit, spec);
    }
    @Override public MaterialReceipt setMaterialStatus(long tenantId, String code, String status) {
        return materials.setStatus(tenantId, code, status);
    }
    @Override public WarehouseReceipt findWarehouse(long tenantId, String code) { return warehouses.findByCode(tenantId, code); }
    @Override public MasterPage<WarehouseReceipt> searchWarehouses(long tenantId, String keyword, String status, int pageNum, int pageSize) {
        return warehouses.search(tenantId, keyword, status, pageNum, pageSize);
    }
    @Override public WarehouseReceipt createWarehouse(long tenantId, String code, String name, Long orgId) {
        return warehouses.create(tenantId, code, name, orgId);
    }
    @Override public WarehouseReceipt updateWarehouse(long tenantId, String code, String name, Long orgId) {
        return warehouses.update(tenantId, code, name, orgId);
    }
    @Override public WarehouseReceipt setWarehouseStatus(long tenantId, String code, String status) {
        return warehouses.setStatus(tenantId, code, status);
    }
}
