package com.mom.manufacturing.api;

import com.mom.manufacturing.persistence.bom.BomRevisionReceipt;
import com.mom.manufacturing.persistence.bom.BomSubstituteReceipt;
import com.mom.manufacturing.persistence.inventory.InventoryReservationReceipt;
import com.mom.manufacturing.persistence.inventory.InventoryMovementReceipt;
import com.mom.manufacturing.persistence.material.MaterialReceipt;
import com.mom.manufacturing.persistence.material.WarehouseReceipt;
import com.mom.manufacturing.persistence.routing.RoutingRevisionReceipt;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/mom/api/v1")
public final class ManufacturingApiController {
    private final ManufacturingApiService service;
    public ManufacturingApiController(ManufacturingApiService service) { this.service = service; }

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

    @GetMapping("/materials/{materialCode}")
    public MaterialReceipt findMaterial(@PathVariable("materialCode") String materialCode) {
        return service.findMaterial(materialCode);
    }
    @GetMapping("/warehouses/{warehouseCode}")
    public WarehouseReceipt findWarehouse(@PathVariable("warehouseCode") String warehouseCode) {
        return service.findWarehouse(warehouseCode);
    }
}
