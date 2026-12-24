package com.mom.manufacturing.inventory;

import com.mom.manufacturing.bom.BomRequirement;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BomAvailabilityCheckerTest {
    private final BomAvailabilityChecker checker = new BomAvailabilityChecker();

    @Test void aggregatesWarehousesAfterReservationsAndSafetyStock() {
        var demand = List.of(new BomRequirement("WHEEL", "PCS", new BigDecimal("2"), new BigDecimal("20")));
        var stock = List.of(
            position("T1", "WH-A", "30", "5", "3"),
            position("T1", "WH-B", "10", "2", "0"));
        var shortages = checker.findShortages("T1", demand, stock);
        assertTrue(shortages.isEmpty());
    }

    @Test void reportsOnlyNetShortageAndIgnoresOtherTenantStock() {
        var demand = List.of(new BomRequirement("WHEEL", "PCS", new BigDecimal("1"), new BigDecimal("20")));
        var stock = List.of(
            position("T1", "WH-A", "15", "3", "2"),
            position("T2", "WH-B", "100", "0", "0"));
        var shortages = checker.findShortages("T1", demand, stock);
        assertEquals(1, shortages.size());
        assertEquals(0, new BigDecimal("10").compareTo(shortages.get(0).availableQuantity()));
        assertEquals(0, new BigDecimal("10").compareTo(shortages.get(0).shortageQuantity()));
    }

    @Test void clampsNegativeNetAvailabilityToZero() {
        var demand = List.of(new BomRequirement("WHEEL", "PCS", BigDecimal.ONE, new BigDecimal("2")));
        var shortages = checker.findShortages("T1", demand, List.of(position("T1", "WH-A", "1", "1", "1")));
        assertEquals(0, new BigDecimal("2").compareTo(shortages.get(0).shortageQuantity()));
    }

    @Test void rejectsUnitConflictsAndNegativeInventory() {
        var demand = List.of(new BomRequirement("WHEEL", "PCS", BigDecimal.ONE, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> checker.findShortages("T1", demand,
            List.of(position("T1", "WH-A", "2", "0", "0", "BOX"))));
        assertThrows(IllegalArgumentException.class,
            () -> position("T1", "WH-A", "-1", "0", "0"));
    }

    private static InventoryPosition position(String tenant, String warehouse, String onHand,
                                               String reserved, String safety) {
        return position(tenant, warehouse, onHand, reserved, safety, "PCS");
    }
    private static InventoryPosition position(String tenant, String warehouse, String onHand,
                                               String reserved, String safety, String unit) {
        return new InventoryPosition(tenant, "WHEEL", warehouse, unit, new BigDecimal(onHand),
            new BigDecimal(reserved), new BigDecimal(safety));
    }
}
