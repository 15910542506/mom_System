package com.mom.manufacturing.api;

import com.mom.manufacturing.persistence.inventory.InventoryReservationReceipt;
import com.mom.manufacturing.persistence.routing.RoutingRevisionReceipt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** REST endpoints; tenant identity is resolved by the upstream MOM request interceptor. */
@RestController
@RequestMapping("/mom/api/v1")
public final class ManufacturingApiController {
    private final ManufacturingApiService service;

    public ManufacturingApiController(ManufacturingApiService service) {
        this.service = service;
    }

    @PostMapping("/inventory/reservations")
    public InventoryReservationReceipt reserve(@RequestBody ManufacturingApiService.ReserveRequest request) {
        return service.reserve(request);
    }

    @PostMapping("/inventory/reservations/{reservationNo}/{lineNo}/release")
    public InventoryReservationReceipt release(@PathVariable("reservationNo") String reservationNo, @PathVariable("lineNo") int lineNo) {
        return service.releaseReservation(reservationNo, lineNo);
    }

    @PostMapping("/inventory/reservations/{reservationNo}/{lineNo}/consume")
    public InventoryReservationReceipt consume(@PathVariable String reservationNo, @PathVariable int lineNo) {
        return service.consumeReservation(reservationNo, lineNo);
    }

    @PostMapping("/routings/drafts")
    public RoutingRevisionReceipt createRoutingDraft(@RequestBody ManufacturingApiService.RoutingDraftRequest request) {
        return service.createRoutingDraft(request);
    }

    @PostMapping("/routings/{routingId}/release")
    public RoutingRevisionReceipt releaseRouting(@PathVariable("routingId") long routingId) {
        return service.releaseRouting(routingId);
    }

    @GetMapping("/routings/effective")
    public List<RoutingRevisionReceipt> findEffectiveRoutings(
            @RequestParam("parentMaterialCode") String parentMaterialCode, @RequestParam("productionDate") LocalDate productionDate) {
        return service.findEffectiveRoutings(parentMaterialCode, productionDate);
    }
}