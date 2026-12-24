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
import com.mom.platform.security.TenantContext;
import com.mom.platform.security.TenantIdentity;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class ManufacturingApiServiceTest {
    @Test void derivesTenantAndActorFromAuthenticatedContext() {
        AtomicReference<InventoryReservationCommand> captured = new AtomicReference<>();
        ManufacturingPersistencePort port = new StubPort() {
            @Override public InventoryReservationReceipt reserve(InventoryReservationCommand command) {
                captured.set(command);
                return new InventoryReservationReceipt(command.reservationNo(), command.reservationLineNo(), command.materialCode(),
                        command.warehouseCode(), command.quantity(), InventoryReservationReceipt.Status.RESERVED);
            }
        };
        ManufacturingApiService service = new ManufacturingApiService(port, permission -> { });
        try (var ignored = TenantContext.open(new TenantIdentity(41, 9001, 0))) {
            service.reserve(new ManufacturingApiService.ReserveRequest("RES-1", 1, "MO", "MO-1", "MAT-1", "WH-1", new BigDecimal("3.000")));
        }
        assertEquals(41L, captured.get().tenantId());
        assertEquals("MAT-1", captured.get().materialCode());
    }
    @Test void deniesCallsWithoutTenantContext() {
        ManufacturingApiService service = new ManufacturingApiService(new StubPort(), permission -> { });
        assertThrows(ManufacturingAccessDeniedException.class, () -> service.releaseReservation("RES-1", 1));
    }
    @Test void consumesWithAuthenticatedActorAndTenant() {
        AtomicReference<long[]> captured = new AtomicReference<>();
        ManufacturingPersistencePort port = new StubPort() {
            @Override public InventoryReservationReceipt consumeReservation(long tenant, String no, int line, long actor) {
                captured.set(new long[]{tenant, actor}); return null;
            }
        };
        try (var ignored = TenantContext.open(new TenantIdentity(72, 1200, 0))) {
            new ManufacturingApiService(port, permission -> { }).consumeReservation("RES-2", 1);
        }
        assertArrayEquals(new long[]{72, 1200}, captured.get());
    }
    @Test void checksEndpointPermissionBeforePersistenceMutation() {
        AtomicReference<String> permission = new AtomicReference<>();
        AtomicReference<InventoryReservationCommand> captured = new AtomicReference<>();
        ManufacturingPersistencePort port = new StubPort() {
            @Override public InventoryReservationReceipt reserve(InventoryReservationCommand command) { captured.set(command); return null; }
        };
        try (var ignored = TenantContext.open(new TenantIdentity(8, 99, 0))) {
            new ManufacturingApiService(port, permission::set).reserve(new ManufacturingApiService.ReserveRequest("RES-P", 1, "MO", "MO-P", "MAT-P", "WH-P", new BigDecimal("1")));
        }
        assertEquals("mom:inventory:reservation:add", permission.get());
        assertNotNull(captured.get());
    }
    @Test void deniedPermissionStopsBeforePersistence() {
        AtomicReference<Boolean> called = new AtomicReference<>(false);
        ManufacturingPersistencePort port = new StubPort() {
            @Override public InventoryReservationReceipt reserve(InventoryReservationCommand command) { called.set(true); return null; }
        };
        try (var ignored = TenantContext.open(new TenantIdentity(8, 99, 0))) {
            ManufacturingApiService service = new ManufacturingApiService(port, permission -> { throw new SecurityException("denied"); });
            assertThrows(SecurityException.class, () -> service.reserve(new ManufacturingApiService.ReserveRequest("RES-D", 1, "MO", "MO-D", "MAT-D", "WH-D", new BigDecimal("1"))));
        }
        assertFalse(called.get());
    }
    @Test void bomCreationUsesAuthenticatedTenantAndChecksPermission() {
        AtomicReference<BomRevisionDraftCommand> captured = new AtomicReference<>();
        ManufacturingPersistencePort port = new StubPort() {
            @Override public BomRevisionReceipt createBomDraft(BomRevisionDraftCommand command) { captured.set(command); return null; }
        };
        AtomicReference<String> permission = new AtomicReference<>();
        try (var ignored = TenantContext.open(new TenantIdentity(88, 901, 0))) {
            new ManufacturingApiService(port, permission::set).createBomDraft(new ManufacturingApiService.BomDraftRequest(
                    "BOM-1", "PARENT", 1, LocalDate.parse("2026-01-01"), null, "initial",
                    List.of(new ManufacturingApiService.BomLineRequest(10, "CHILD", new BigDecimal("2"), "EA", BigDecimal.ZERO, "PICK"))));
        }
        assertEquals(88L, captured.get().tenantId());
        assertEquals("mom:bom:add", permission.get());
        assertEquals("CHILD", captured.get().lines().get(0).componentMaterialCode());
    }
    @Test void effectiveBomQueryUsesAuthenticatedTenantAndDedicatedPermission() {
        AtomicReference<long[]> captured = new AtomicReference<>();
        AtomicReference<String> permission = new AtomicReference<>();
        LocalDate productionDate = LocalDate.parse("2026-06-01");
        ManufacturingPersistencePort port = new StubPort() {
            @Override public List<BomRevisionReceipt> findEffectiveBoms(long tenant, String parent, LocalDate date) {
                captured.set(new long[]{tenant});
                assertEquals("STROLLER-FRAME", parent);
                assertEquals(productionDate, date);
                return List.of();
            }
        };
        try (var ignored = TenantContext.open(new TenantIdentity(901, 77, 0))) {
            new ManufacturingApiService(port, permission::set)
                    .findEffectiveBoms("STROLLER-FRAME", productionDate);
        }
        assertArrayEquals(new long[]{901}, captured.get());
        assertEquals("mom:bom:query", permission.get());
    }
    @Test void effectiveBomQueryFailsClosedWithoutTenantContext() {
        ManufacturingApiService service = new ManufacturingApiService(new StubPort(), permission -> { });
        assertThrows(ManufacturingAccessDeniedException.class,
                () -> service.findEffectiveBoms("STROLLER-FRAME", LocalDate.parse("2026-06-01")));
    }
    @Test void materialLookupUsesAuthenticatedTenantAndDedicatedPermission() {
        AtomicReference<Long> tenant = new AtomicReference<>();
        AtomicReference<String> permission = new AtomicReference<>();
        ManufacturingPersistencePort port = new StubPort() {
            @Override public MaterialReceipt findMaterial(long tenantId, String code) {
                tenant.set(tenantId);
                assertEquals("STROLLER-FRAME", code);
                return new MaterialReceipt(1, tenantId, code, "童车车架", "SEMI_FINISHED", "EA", "ENABLED", null);
            }
        };
        try (var ignored = TenantContext.open(new TenantIdentity(901, 77, 0))) {
            MaterialReceipt result = new ManufacturingApiService(port, permission::set).findMaterial("STROLLER-FRAME");
            assertEquals("童车车架", result.materialName());
        }
        assertEquals(901L, tenant.get());
        assertEquals("mom:material:query", permission.get());
    }
    @Test void materialLookupFailsClosedWithoutTenantContext() {
        ManufacturingApiService service = new ManufacturingApiService(new StubPort(), permission -> { });
        assertThrows(ManufacturingAccessDeniedException.class, () -> service.findMaterial("STROLLER-FRAME"));
    }
    @Test void warehouseLookupUsesAuthenticatedTenantAndDedicatedPermission() {
        AtomicReference<Long> tenant = new AtomicReference<>();
        AtomicReference<String> permission = new AtomicReference<>();
        ManufacturingPersistencePort port = new StubPort() {
            @Override public WarehouseReceipt findWarehouse(long tenantId, String code) {
                tenant.set(tenantId);
                assertEquals("WH-MAIN", code);
                return new WarehouseReceipt(1, tenantId, code, "主仓库", "ENABLED", 7001L);
            }
        };
        try (var ignored = TenantContext.open(new TenantIdentity(902, 77, 0))) {
            WarehouseReceipt result = new ManufacturingApiService(port, permission::set).findWarehouse("WH-MAIN");
            assertEquals("主仓库", result.warehouseName());
        }
        assertEquals(902L, tenant.get());
        assertEquals("mom:warehouse:query", permission.get());
    }
    @Test void warehouseLookupFailsClosedWithoutTenantContext() {
        ManufacturingApiService service = new ManufacturingApiService(new StubPort(), permission -> { });
        assertThrows(ManufacturingAccessDeniedException.class, () -> service.findWarehouse("WH-MAIN"));
    }
    @Test void inventoryMovementUsesAuthenticatedTenantActorAndTypePermission() {
        AtomicReference<InventoryMovementCommand> captured = new AtomicReference<>();
        AtomicReference<String> permission = new AtomicReference<>();
        ManufacturingPersistencePort port = new StubPort() {
            @Override public InventoryMovementReceipt postInventoryMovement(InventoryMovementCommand command) {
                captured.set(command);
                return new InventoryMovementReceipt(command.transactionNo(), command.idempotencyKey(),
                        command.materialCode(), command.warehouseCode(), command.type(), command.quantityDelta(),
                        new BigDecimal("50"), BigDecimal.ZERO, 1, false);
            }
        };
        try (var ignored = TenantContext.open(new TenantIdentity(901, 77, 0))) {
            var request = new ManufacturingApiService.InventoryMovementRequest("RCV-API-1", "IDEMP-API-1",
                    "STROLLER-FRAME", "WH-MAIN", InventoryMovementCommand.Type.RECEIPT,
                    new BigDecimal("50"), "PURCHASE_RECEIPT", "PR-1", "initial stock");
            new ManufacturingApiService(port, permission::set).postInventoryMovement(request);
        }
        assertEquals(901L, captured.get().tenantId());
        assertEquals(77L, captured.get().actorUserId());
        assertEquals("mom:inventory:receipt:add", permission.get());
    }
    @Test void lotAwareInventoryMovementPassesLotAndAuthenticatedIdentity() {
        AtomicReference<InventoryMovementCommand> captured=new AtomicReference<>();
        AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public InventoryMovementReceipt postInventoryMovement(InventoryMovementCommand command) {
                captured.set(command);
                return null;
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(501,601,0))) {
            var request=new ManufacturingApiService.InventoryMovementRequest("LOT-RCV-1","LOT-IDEM-1","FRAME","WH1",
                InventoryMovementCommand.Type.RECEIPT,BigDecimal.TEN,"PURCHASE_RECEIPT","PR-LOT-1","lot receipt","LOT-A");
            new ManufacturingApiService(port,permission::set).postInventoryMovement(request);
        }
        assertEquals("LOT-A",captured.get().lotNo());
        assertEquals(501L,captured.get().tenantId());
        assertEquals(601L,captured.get().actorUserId());
        assertEquals("mom:inventory:receipt:add",permission.get());
    }

    @Test void inventoryMovementFailsClosedWithoutTenantContext() {
        var request = new ManufacturingApiService.InventoryMovementRequest("RCV-API-2", "IDEMP-API-2",
                "STROLLER-FRAME", "WH-MAIN", InventoryMovementCommand.Type.RECEIPT,
                BigDecimal.ONE, null, null, null);
        assertThrows(ManufacturingAccessDeniedException.class,
                () -> new ManufacturingApiService(new StubPort(), permission -> { }).postInventoryMovement(request));
    }
    @Test void materialMutationUsesAuthenticatedTenantAndDedicatedPermission() {
        AtomicReference<Long> tenant = new AtomicReference<>();
        AtomicReference<String> permission = new AtomicReference<>();
        ManufacturingPersistencePort port = new StubPort() {
            @Override public MaterialReceipt createMaterial(long tenantId, String code, String name, String type, String unit, String spec) {
                tenant.set(tenantId);
                return new MaterialReceipt(100, tenantId, code, name, type, unit, "ENABLED", spec);
            }
        };
        try (var ignored = TenantContext.open(new TenantIdentity(77, 901, 0))) {
            MaterialReceipt result = new ManufacturingApiService(port, permission::set).createMaterial(
                    new ManufacturingApiService.MaterialCreateRequest("MAT-NEW", "新物料", "RAW", "KG", null));
            assertEquals("MAT-NEW", result.materialCode());
        }
        assertEquals(77L, tenant.get());
        assertEquals("mom:material:add", permission.get());
    }
    @Test void warehouseMutationUsesAuthenticatedTenantAndDedicatedPermission() {
        AtomicReference<Long> tenant = new AtomicReference<>();
        AtomicReference<String> permission = new AtomicReference<>();
        ManufacturingPersistencePort port = new StubPort() {
            @Override public WarehouseReceipt createWarehouse(long tenantId, String code, String name, Long orgId) {
                tenant.set(tenantId);
                return new WarehouseReceipt(101, tenantId, code, name, "ENABLED", orgId);
            }
        };
        try (var ignored = TenantContext.open(new TenantIdentity(78, 902, 0))) {
            WarehouseReceipt result = new ManufacturingApiService(port, permission::set).createWarehouse(
                    new ManufacturingApiService.WarehouseCreateRequest("WH-NEW", "新仓库", null));
            assertEquals("WH-NEW", result.warehouseCode());
        }
        assertEquals(78L, tenant.get());
        assertEquals("mom:warehouse:add", permission.get());
    }
    @Test void inventoryBalanceQueryUsesAuthenticatedTenantAndDedicatedPermission() {
        AtomicReference<Long> tenant = new AtomicReference<>();
        AtomicReference<String> permission = new AtomicReference<>();
        ManufacturingPersistencePort port = new StubPort() {
            @Override public InventoryBalanceReceipt findInventoryBalance(long tenantId, String material, String warehouse) {
                tenant.set(tenantId);
                return new InventoryBalanceReceipt(tenantId, material, warehouse, new BigDecimal("100"),
                        new BigDecimal("10"), new BigDecimal("5"), new BigDecimal("85"), 2);
            }
        };
        try (var ignored = TenantContext.open(new TenantIdentity(88, 903, 0))) {
            InventoryBalanceReceipt result = new ManufacturingApiService(port, permission::set)
                    .findInventoryBalance("FRAME", "WH1");
            assertEquals(0, new BigDecimal("85").compareTo(result.availableQuantity()));
        }
        assertEquals(88L, tenant.get());
        assertEquals("mom:inventory:balance:query", permission.get());
    }
    @Test void inventoryTransactionQueryUsesAuthenticatedTenantAndDedicatedPermission() {
        AtomicReference<Long> tenant = new AtomicReference<>();
        AtomicReference<String> permission = new AtomicReference<>();
        ManufacturingPersistencePort port = new StubPort() {
            @Override public List<InventoryTransactionReceipt> findInventoryTransactions(long tenantId, String material,
                    String warehouse, LocalDateTime from, LocalDateTime to, int limit) {
                tenant.set(tenantId);
                assertEquals("FRAME", material);
                assertEquals("WH1", warehouse);
                assertEquals(25, limit);
                return List.of();
            }
        };
        try (var ignored = TenantContext.open(new TenantIdentity(89, 904, 0))) {
            new ManufacturingApiService(port, permission::set).findInventoryTransactions("FRAME", "WH1",
                    LocalDateTime.parse("2026-12-01T00:00:00"), null, 25);
        }
        assertEquals(89L, tenant.get());
        assertEquals("mom:inventory:transaction:query", permission.get());
    }
    @Test void materialAndWarehouseSearchUseAuthenticatedTenantAndReadPermissions() {
        AtomicReference<Long> materialTenant = new AtomicReference<>();
        AtomicReference<Long> warehouseTenant = new AtomicReference<>();
        AtomicReference<String> permission = new AtomicReference<>();
        ManufacturingPersistencePort port = new StubPort() {
            @Override public MasterPage<MaterialReceipt> searchMaterials(long tenantId, String keyword, String type,
                    String status, int pageNum, int pageSize) {
                materialTenant.set(tenantId);
                assertEquals("FRAME", keyword);
                assertEquals(2, pageNum);
                return new MasterPage<>(List.of(), 3, pageNum, pageSize);
            }
            @Override public MasterPage<WarehouseReceipt> searchWarehouses(long tenantId, String keyword,
                    String status, int pageNum, int pageSize) {
                warehouseTenant.set(tenantId);
                assertEquals("WH", keyword);
                return new MasterPage<>(List.of(), 1, pageNum, pageSize);
            }
        };
        try (var ignored = TenantContext.open(new TenantIdentity(91, 905, 0))) {
            var service = new ManufacturingApiService(port, permission::set);
            assertEquals(3, service.searchMaterials("FRAME", null, "ENABLED", 2, 10).total());
            assertEquals("mom:material:query", permission.get());
            assertEquals(1, service.searchWarehouses("WH", "ENABLED", 1, 10).total());
            assertEquals("mom:warehouse:query", permission.get());
        }
        assertEquals(91L, materialTenant.get());
        assertEquals(91L, warehouseTenant.get());
    }
    @Test void purchaseOrderDraftUsesAuthenticatedTenantAndPermission() {
        AtomicReference<com.mom.manufacturing.persistence.purchasing.PurchaseOrderDraftCommand> captured=new AtomicReference<>();
        AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt createPurchaseOrderDraft(
                    com.mom.manufacturing.persistence.purchasing.PurchaseOrderDraftCommand command) {
                captured.set(command); return null;
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(333,444,0))) {
            new ManufacturingApiService(port,permission::set).createPurchaseOrderDraft(
                    new ManufacturingApiService.PurchaseOrderDraftRequest("PO-API-1","SUP-1",
                            LocalDate.parse("2026-12-24"),null,"CNY",BigDecimal.ONE,null,
                            List.of(new ManufacturingApiService.PurchaseOrderLineRequest("MAT-1","WH-1",
                                    BigDecimal.TEN,"EA",new BigDecimal("2.5"),null,null))));
        }
        assertEquals(333L,captured.get().tenantId());
        assertEquals("SUP-1",captured.get().supplierCode());
        assertEquals(444L,captured.get().buyerUserId());
        assertEquals("mom:purchase-order:add",permission.get());
    }

    @Test void purchaseReceiptUsesAuthenticatedTenantAndActorPermission() {
        AtomicReference<com.mom.manufacturing.persistence.purchasing.PurchaseReceiptPostCommand> captured=new AtomicReference<>();
        AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public com.mom.manufacturing.persistence.purchasing.PurchaseReceiptReceipt postPurchaseReceipt(
                    com.mom.manufacturing.persistence.purchasing.PurchaseReceiptPostCommand command) {
                captured.set(command); return null;
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(555,666,0))) {
            new ManufacturingApiService(port,permission::set).postPurchaseReceipt(
                    new ManufacturingApiService.PurchaseReceiptRequest("PR-API-1","IDEMP-1","PO-API-1",
                            java.time.Instant.parse("2026-12-24T08:00:00Z"),null,
                            List.of(new ManufacturingApiService.PurchaseReceiptLineRequest(9001,
                                    new BigDecimal("5"),new BigDecimal("4"),BigDecimal.ONE,null))));
        }
        assertEquals(555L,captured.get().tenantId());
        assertEquals(666L,captured.get().receivedBy());
        assertEquals("mom:purchase-receipt:add",permission.get());
    }

    @Test void purchaseOrderLookupFailsClosedWithoutTenantContext() {
        assertThrows(ManufacturingAccessDeniedException.class,
                ()->new ManufacturingApiService(new StubPort(),permission->{ }).findPurchaseOrder("PO-1"));
    }

    @Test void supplierMutationUsesAuthenticatedTenantAndPermission() {
        AtomicReference<Long> tenant=new AtomicReference<>();
        AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public com.mom.manufacturing.persistence.supplier.SupplierReceipt createSupplier(long tenantId,
                    String code,String name,String contactName,String phone,String email,String address,
                    int paymentDays,String currency,String remark) {
                tenant.set(tenantId);
                return new com.mom.manufacturing.persistence.supplier.SupplierReceipt(1,tenantId,code,name,"ENABLED",
                        contactName,phone,email,address,paymentDays,currency,remark);
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(777,888,0))) {
            var result=new ManufacturingApiService(port,permission::set).createSupplier(
                    new ManufacturingApiService.SupplierCreateRequest("SUP-API","供应商",null,null,
                            "supplier@example.test",null,30,"CNY",null));
            assertEquals("SUP-API",result.supplierCode());
        }
        assertEquals(777L,tenant.get());
        assertEquals("mom:supplier:add",permission.get());
    }

    @Test void purchaseOrderSearchUsesAuthenticatedTenantAndQueryPermission() {
        AtomicReference<Long> tenant=new AtomicReference<>();
        AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public MasterPage<com.mom.manufacturing.persistence.purchasing.PurchaseOrderReceipt> searchPurchaseOrders(
                    long tenantId,String keyword,String status,LocalDate from,LocalDate to,int pageNum,int pageSize) {
                tenant.set(tenantId);
                return new MasterPage<>(List.of(),0,pageNum,pageSize);
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(901,902,0))) {
            new ManufacturingApiService(port,permission::set).searchPurchaseOrders(
                    "PO-","RELEASED",LocalDate.parse("2026-12-01"),null,1,20);
        }
        assertEquals(901L,tenant.get());
        assertEquals("mom:purchase-order:query",permission.get());
    }

    @Test void purchaseReceiptSearchUsesAuthenticatedTenantAndQueryPermission() {
        AtomicReference<Long> tenant=new AtomicReference<>();
        AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public MasterPage<com.mom.manufacturing.persistence.purchasing.PurchaseReceiptReceipt> searchPurchaseReceipts(
                    long tenantId,String purchaseOrderNo,String status,java.time.Instant from,java.time.Instant to,int pageNum,int pageSize) {
                tenant.set(tenantId);
                assertEquals("PO-RECEIPT",purchaseOrderNo);
                assertEquals("POSTED",status);
                return new MasterPage<>(List.of(),0,pageNum,pageSize);
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(991,992,0))) {
            new ManufacturingApiService(port,permission::set).searchPurchaseReceipts("PO-RECEIPT","POSTED",
                    java.time.Instant.parse("2026-12-24T00:00:00Z"),null,1,20);
        }
        assertEquals(991L,tenant.get());
        assertEquals("mom:purchase-receipt:query",permission.get());
    }

    @Test void qualityLotCreationUsesAuthenticatedTenantAndActor() {
        AtomicReference<Long> tenant=new AtomicReference<>();AtomicReference<Long> actor=new AtomicReference<>();
        AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public com.mom.manufacturing.persistence.quality.InspectionLotReceipt createInspectionLot(
                    com.mom.manufacturing.persistence.quality.InspectionLotCommand c) {
                tenant.set(c.tenantId());actor.set(c.openedBy());
                return new com.mom.manufacturing.persistence.quality.InspectionLotReceipt(1,c.tenantId(),c.lotNo(),
                    c.qualityPlanId(),c.inspectionType(),c.sourceDocumentType(),c.sourceDocumentNo(),c.sourceDocumentLineId(),
                    c.materialCode(),c.batchNo(),c.inspectionQuantity(),0,java.math.BigDecimal.ZERO,java.math.BigDecimal.ZERO,
                    "OPEN",LocalDateTime.parse("2026-12-24T08:00:00"),null,List.of());
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(841,842,0))) {
            var result=new ManufacturingApiService(port,p->permission.set(p)).createInspectionLot(
                new ManufacturingApiService.InspectionLotRequest("IQ-API",10,"FINAL","WORK_ORDER_OPERATION",
                    "WO-001",11,"FG-001",null,"LOT-001",java.math.BigDecimal.ONE,null));
            assertEquals("IQ-API",result.lotNo());
        }
        assertEquals(841L,tenant.get());assertEquals(842L,actor.get());assertEquals("mom:quality:lot:add",permission.get());
    }

    @Test void mrpCalculationUsesAuthenticatedTenantAndPermission() {
        AtomicReference<Long> tenant=new AtomicReference<>();AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public com.mom.manufacturing.persistence.mrp.MrpPlanningReceipt calculateMrp(long tenantId,String parent,
                    java.math.BigDecimal quantity,LocalDate date,int scale) {
                tenant.set(tenantId);
                return new com.mom.manufacturing.persistence.mrp.MrpPlanningReceipt(tenantId,parent,quantity,date,List.of(),List.of(),List.of(),List.of());
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(831,832,0))) {
            var result=new ManufacturingApiService(port,permission::set).calculateMrp(
                new ManufacturingApiService.MrpCalculationRequest("FG-001",java.math.BigDecimal.TEN,LocalDate.parse("2026-12-24"),3));
            assertEquals("FG-001",result.parentMaterialCode());
        }
        assertEquals(831L,tenant.get());assertEquals("mom:mrp:calculate",permission.get());
    }

    @Test void workOrderSearchUsesAuthenticatedTenantAndQueryPermission() {
        AtomicReference<Long> tenant=new AtomicReference<>();
        AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public MasterPage<com.mom.manufacturing.persistence.production.WorkOrderReceipt> searchWorkOrders(
                    long tenantId,String keyword,String status,String productionOrderNo,int pageNum,int pageSize) {
                tenant.set(tenantId);
                assertEquals("WO-",keyword);assertEquals("RELEASED",status);assertEquals("MO-1",productionOrderNo);
                return new MasterPage<>(List.of(),4,pageNum,pageSize);
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(851,852,0))) {
            var result=new ManufacturingApiService(port,permission::set).searchWorkOrders("WO-","RELEASED","MO-1",2,10);
            assertEquals(4,result.total());
        }
        assertEquals(851L,tenant.get());assertEquals("mom:work-order:query",permission.get());
    }

    @Test void workOrderSearchFailsClosedWithoutTenantContext() {
        assertThrows(ManufacturingAccessDeniedException.class,
            ()->new ManufacturingApiService(new StubPort(),p->{ }).searchWorkOrders(null,null,null,1,20));
    }

    @Test void productionOrderCreationUsesAuthenticatedTenantAndPermission() {
        AtomicReference<Long> tenant=new AtomicReference<>();AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public com.mom.manufacturing.persistence.production.ProductionOrderReceipt createProductionOrder(com.mom.manufacturing.persistence.production.ProductionOrderCommand c) {
                tenant.set(c.tenantId());
                return new com.mom.manufacturing.persistence.production.ProductionOrderReceipt(1,c.tenantId(),c.productionOrderNo(),
                    c.salesOrderId(),c.salesOrderLineId(),c.productMaterialCode(),c.plannedQuantity(),java.math.BigDecimal.ZERO,
                    java.math.BigDecimal.ZERO,"DRAFT",c.plannedStartDate(),c.dueDate(),c.bomId(),c.routingId(),c.lotNo(),c.priorityNo(),c.remark());
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(821,822,0))) {
            var result=new ManufacturingApiService(port,permission::set).createProductionOrder(
                new ManufacturingApiService.ProductionOrderRequest("MO-API",1,2,"FG-001",java.math.BigDecimal.ONE,
                    null,LocalDate.parse("2027-01-01"),3,4,null,5,null));
            assertEquals("MO-API",result.productionOrderNo());
        }
        assertEquals(821L,tenant.get());assertEquals("mom:production-order:add",permission.get());
    }

    @Test void salesOrderCreateUsesAuthenticatedTenantAndAddPermission() {
        AtomicReference<Long> tenant=new AtomicReference<>(); AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public com.mom.manufacturing.persistence.sales.SalesOrderReceipt createSalesOrderDraft(com.mom.manufacturing.persistence.sales.SalesOrderDraftCommand c) {
                tenant.set(c.tenantId());
                return new com.mom.manufacturing.persistence.sales.SalesOrderReceipt(1,c.tenantId(),c.salesOrderNo(),c.customerCode(),c.orderDate(),c.requestedDeliveryDate(),"DRAFT",c.currencyCode(),java.math.BigDecimal.ZERO,c.remark(),List.of());
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(811,812,0))) {
            var result=new ManufacturingApiService(port,permission::set).createSalesOrderDraft(new ManufacturingApiService.SalesOrderDraftRequest("SO-API","CUS-001",LocalDate.parse("2026-12-24"),null,"CNY",null,List.of(new ManufacturingApiService.SalesOrderLineRequest("FG-001",java.math.BigDecimal.ONE,"件",java.math.BigDecimal.TEN,null,null))));
            assertEquals("SO-API",result.salesOrderNo());
        }
        assertEquals(811L,tenant.get()); assertEquals("mom:sales-order:add",permission.get());
    }

    @Test void customerSearchUsesAuthenticatedTenantAndDedicatedPermission() {
        AtomicReference<Long> tenant=new AtomicReference<>();
        AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public MasterPage<com.mom.manufacturing.persistence.customer.CustomerReceipt> searchCustomers(
                    long tenantId,String keyword,String status,int pageNum,int pageSize) {
                tenant.set(tenantId);
                assertEquals("童车",keyword);
                return new MasterPage<>(List.of(),0,pageNum,pageSize);
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(701,702,0))) {
            new ManufacturingApiService(port,permission::set).searchCustomers("童车","ENABLED",1,20);
        }
        assertEquals(701L,tenant.get());
        assertEquals("mom:customer:query",permission.get());
    }

    @Test void customerMutationUsesAuthenticatedTenantAndPermission() {
        AtomicReference<Long> tenant=new AtomicReference<>();
        AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public com.mom.manufacturing.persistence.customer.CustomerReceipt createCustomer(long tenantId,
                    String code,String name,String region,int creditDays,String contactName,String phone,String email,String address,String remark) {
                tenant.set(tenantId);
                return new com.mom.manufacturing.persistence.customer.CustomerReceipt(1,tenantId,code,name,"ENABLED",
                        region,creditDays,contactName,phone,email,address,remark);
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(703,704,0))) {
            var result=new ManufacturingApiService(port,permission::set).createCustomer(
                    new ManufacturingApiService.CustomerCreateRequest("CUS-NEW","新客户","华东",30,null,null,null,null,null));
            assertEquals("CUS-NEW",result.customerCode());
        }
        assertEquals(703L,tenant.get());
        assertEquals("mom:customer:add",permission.get());
    }

    @Test void workOrderMaterialRequestUsesAuthenticatedActorTenantAndDedicatedPermission() {
        AtomicReference<com.mom.manufacturing.persistence.inventory.WorkOrderMaterialRequestCommand> captured=new AtomicReference<>();
        AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public com.mom.manufacturing.persistence.inventory.JdbcWorkOrderMaterialService.RequestReceipt
                    createWorkOrderMaterialRequest(com.mom.manufacturing.persistence.inventory.WorkOrderMaterialRequestCommand command) {
                captured.set(command);
                return new com.mom.manufacturing.persistence.inventory.JdbcWorkOrderMaterialService.RequestReceipt(command.requestNo(),"DRAFT",command.lines().size());
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(701,702,0))) {
            var request=new ManufacturingApiService.WorkOrderMaterialRequest("MR-API-1",
                com.mom.manufacturing.persistence.inventory.WorkOrderMaterialRequestCommand.RequestType.ISSUE,
                "WO-API-1",20,List.of(new ManufacturingApiService.MaterialRequestLine(10,"FRAME","WH1","LOT-A",BigDecimal.ONE,null)),null);
            var receipt=new ManufacturingApiService(port,permission::set).createWorkOrderMaterialRequest(request);
            assertEquals("MR-API-1",receipt.requestNo());
        }
        assertEquals(701L,captured.get().tenantId());
        assertEquals(702L,captured.get().requestedBy());
        assertEquals("LOT-A",captured.get().lines().get(0).lotNo());
        assertEquals("mom:work-order-material:add",permission.get());
    }

    @Test void finishedGoodsReceiptUsesAuthenticatedActorTenantAndPermission() {
        AtomicReference<com.mom.manufacturing.persistence.production.FinishedGoodsReceiptCommand> captured=new AtomicReference<>();
        AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public com.mom.manufacturing.persistence.production.JdbcFinishedGoodsReceiptService.FinishedGoodsReceiptReceipt
                    postFinishedGoodsReceipt(com.mom.manufacturing.persistence.production.FinishedGoodsReceiptCommand command) {
                captured.set(command);
                return null;
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(801,802,0))) {
            new ManufacturingApiService(port,permission::set).postFinishedGoodsReceipt(
                new ManufacturingApiService.FinishedGoodsReceiptRequest("FG-R-1","FG-K-1","WO-1","WH-FG","LOT-1",
                    BigDecimal.ONE,java.time.Instant.parse("2026-12-24T08:00:00Z"),"test"));
        }
        assertEquals(801L,captured.get().tenantId());
        assertEquals(802L,captured.get().actorUserId());
        assertEquals("mom:finished-goods:receipt:add",permission.get());
    }

    @Test void salesShipmentUsesAuthenticatedActorTenantAndPermission() {
        AtomicReference<com.mom.manufacturing.persistence.sales.SalesShipmentCommand> captured=new AtomicReference<>();
        AtomicReference<String> permission=new AtomicReference<>();
        ManufacturingPersistencePort port=new StubPort() {
            @Override public com.mom.manufacturing.persistence.sales.JdbcSalesShipmentService.SalesShipmentReceipt
                    postSalesShipment(com.mom.manufacturing.persistence.sales.SalesShipmentCommand command) {
                captured.set(command);
                return null;
            }
        };
        try(var ignored=TenantContext.open(new TenantIdentity(803,804,0))) {
            new ManufacturingApiService(port,permission::set).postSalesShipment(
                new ManufacturingApiService.SalesShipmentRequest("SH-1","SH-K-1","SO-1",
                    java.time.Instant.parse("2026-12-24T08:00:00Z"),"test",
                    List.of(new ManufacturingApiService.SalesShipmentLineRequest(10,99,"WH-FG","LOT-1",BigDecimal.ONE,null))));
        }
        assertEquals(803L,captured.get().tenantId());
        assertEquals(804L,captured.get().shippedBy());
        assertEquals(99L,captured.get().lines().get(0).salesOrderLineId());
        assertEquals("mom:sales-shipment:add",permission.get());
    }

    private static class StubPort implements ManufacturingPersistencePort {
        @Override public InventoryReservationReceipt reserve(InventoryReservationCommand command) { return null; }
        @Override public InventoryMovementReceipt postInventoryMovement(InventoryMovementCommand command) { return null; }
        @Override public InventoryBalanceReceipt findInventoryBalance(long tenant, String material, String warehouse) { return null; }
        @Override public List<InventoryTransactionReceipt> findInventoryTransactions(long tenant, String material, String warehouse, LocalDateTime from, LocalDateTime to, int limit) { return List.of(); }
        @Override public InventoryReservationReceipt releaseReservation(long tenant, String no, int line) { return null; }
        @Override public InventoryReservationReceipt consumeReservation(long tenant, String no, int line, long actor) { return null; }
        @Override public RoutingRevisionReceipt createRoutingDraft(RoutingRevisionDraftCommand command) { return null; }
        @Override public RoutingRevisionReceipt releaseRouting(long tenant, long id) { return null; }
        @Override public List<RoutingRevisionReceipt> findEffectiveRoutings(long tenant, String code, LocalDate date) { return List.of(); }
        @Override public BomRevisionReceipt createBomDraft(BomRevisionDraftCommand command) { return null; }
        @Override public BomRevisionReceipt releaseBom(long tenant, long id, long actor) { return null; }
        @Override public List<BomRevisionReceipt> findEffectiveBoms(long tenant, String parent, LocalDate date) { return List.of(); }
        @Override public BomSubstituteReceipt createBomSubstituteDraft(BomSubstituteCommand command) { return null; }
        @Override public BomSubstituteReceipt releaseBomSubstitute(long tenant, long id) { return null; }
        @Override public List<BomSubstituteReceipt> findEffectiveBomSubstitutes(long tenant, long lineId, LocalDate date) { return List.of(); }
        @Override public MaterialReceipt findMaterial(long tenant, String code) { return null; }
        @Override public MasterPage<MaterialReceipt> searchMaterials(long tenant, String keyword, String type, String status, int pageNum, int pageSize) { return new MasterPage<>(List.of(), 0, pageNum, pageSize); }
        @Override public MaterialReceipt createMaterial(long tenant, String code, String name, String type, String unit, String spec) { return null; }
        @Override public MaterialReceipt updateMaterial(long tenant, String code, String name, String type, String unit, String spec) { return null; }
        @Override public MaterialReceipt setMaterialStatus(long tenant, String code, String status) { return null; }
        @Override public WarehouseReceipt findWarehouse(long tenant, String code) { return null; }
        @Override public MasterPage<WarehouseReceipt> searchWarehouses(long tenant, String keyword, String status, int pageNum, int pageSize) { return new MasterPage<>(List.of(), 0, pageNum, pageSize); }
        @Override public WarehouseReceipt createWarehouse(long tenant, String code, String name, Long orgId) { return null; }
        @Override public WarehouseReceipt updateWarehouse(long tenant, String code, String name, Long orgId) { return null; }
        @Override public WarehouseReceipt setWarehouseStatus(long tenant, String code, String status) { return null; }
    }
}
