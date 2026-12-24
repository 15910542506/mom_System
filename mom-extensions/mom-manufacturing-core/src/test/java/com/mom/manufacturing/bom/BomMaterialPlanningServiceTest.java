package com.mom.manufacturing.bom;

import com.mom.manufacturing.inventory.InventoryPosition;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BomMaterialPlanningServiceTest {
    private final BomMaterialPlanningService service = new BomMaterialPlanningService();
    private static final LocalDate DATE = LocalDate.of(2026, 12, 24);

    @Test void convertsSubstituteDemandAndChecksSubstituteStock() {
        var demand = List.of(req("BEARING", "10"));
        var substitutes = List.of(rule("T1", "PARENT", "BEARING", "BEARING-B", 1, "2",
            LocalDate.of(2026, 1, 1), null, BomSubstitute.Status.RELEASED));
        var inventory = List.of(stock("T1", "BEARING-B", "15", "2", "1"));
        var result = service.plan("T1", "PARENT", DATE, demand, substitutes, inventory);

        assertEquals("BEARING-B", result.plannedMaterials().get(0).plannedMaterialCode());
        assertEquals(0, new BigDecimal("20").compareTo(result.plannedMaterials().get(0).plannedRequiredQuantity()));
        assertEquals(1, result.shortages().size());
        assertEquals(0, new BigDecimal("12").compareTo(result.shortages().get(0).availableQuantity()));
        assertEquals(0, new BigDecimal("8").compareTo(result.shortages().get(0).shortageQuantity()));
    }

    @Test void aggregatesRepeatedPlannedMaterialDemandBeforeComparingStock() {
        var demand = List.of(req("BEARING", "4"), req("BEARING", "6"));
        var inventory = List.of(stock("T1", "BEARING", "8", "0", "0"));
        var result = service.plan("T1", "PARENT", DATE, demand, List.of(), inventory);
        assertEquals(2, result.plannedMaterials().size());
        assertEquals(1, result.shortages().size());
        assertEquals(0, new BigDecimal("10").compareTo(result.shortages().get(0).requiredQuantity()));
        assertEquals(0, new BigDecimal("2").compareTo(result.shortages().get(0).shortageQuantity()));
    }

    @Test void ignoresDraftExpiredAndOtherTenantSubstitutes() {
        var rules = List.of(
            rule("T1", "PARENT", "BEARING", "DRAFT", 1, "1", DATE.minusDays(1), null, BomSubstitute.Status.DRAFT),
            rule("T1", "PARENT", "BEARING", "EXPIRED", 1, "1", DATE.minusDays(5), DATE.minusDays(1), BomSubstitute.Status.RELEASED),
            rule("T2", "PARENT", "BEARING", "OTHER-TENANT", 1, "1", DATE.minusDays(1), null, BomSubstitute.Status.RELEASED));
        var result = service.plan("T1", "PARENT", DATE, List.of(req("BEARING", "3")), rules, List.of());
        assertEquals("BEARING", result.plannedMaterials().get(0).plannedMaterialCode());
    }

    @Test void rejectsAmbiguousBestPriorityAndUnitMismatch() {
        var rules = List.of(
            rule("T1", "PARENT", "BEARING", "ALT-A", 1, "1", DATE.minusDays(1), null, BomSubstitute.Status.RELEASED),
            rule("T1", "PARENT", "BEARING", "ALT-B", 1, "1", DATE.minusDays(1), null, BomSubstitute.Status.RELEASED));
        assertThrows(IllegalStateException.class, () -> service.plan("T1", "PARENT", DATE,
            List.of(req("BEARING", "2")), rules, List.of()));
        assertThrows(IllegalArgumentException.class, () -> service.plan("T1", "PARENT", DATE,
            List.of(req("BEARING", "2")), List.of(), List.of(
                new InventoryPosition("T1", "BEARING", "WH1", "BOX", BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO))));
    }

    private static BomRequirement req(String material, String qty) {
        return new BomRequirement(material, "PCS", BigDecimal.ONE, new BigDecimal(qty));
    }
    private static BomSubstitute rule(String tenant, String parent, String component, String target,
            int priority, String ratio, LocalDate from, LocalDate to, BomSubstitute.Status status) {
        return new BomSubstitute(tenant, parent, component, target, priority, new BigDecimal(ratio), from, to, status);
    }
    private static InventoryPosition stock(String tenant, String material, String onHand, String reserved, String safety) {
        return new InventoryPosition(tenant, material, "WH1", "PCS", new BigDecimal(onHand),
            new BigDecimal(reserved), new BigDecimal(safety));
    }
}
