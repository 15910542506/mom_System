package com.mom.manufacturing.bom;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BomSubstituteSelectorTest {
    private final BomSubstituteSelector selector = new BomSubstituteSelector();
    private static final LocalDate JAN = LocalDate.of(2026, 1, 1);
    private static final LocalDate JUL = LocalDate.of(2026, 7, 1);

    @Test void choosesLowestPriorityNumberAmongReleasedEffectiveRules() {
        var rules = List.of(
            rule("T1", "BIKE", "WHEEL", "WHEEL-B", 20, "1.0", JAN, null, BomSubstitute.Status.RELEASED),
            rule("T1", "BIKE", "WHEEL", "WHEEL-A", 10, "1.5", JAN, null, BomSubstitute.Status.RELEASED),
            rule("T1", "BIKE", "WHEEL", "WHEEL-DRAFT", 1, "1.0", JAN, null, BomSubstitute.Status.DRAFT));
        assertEquals("WHEEL-A", selector.select("T1", "BIKE", "WHEEL", JUL, rules).orElseThrow()
            .substituteMaterialCode());
    }

    @Test void isolatesTenantAndParentAndComponent() {
        var rules = List.of(
            rule("T2", "BIKE", "WHEEL", "OTHER-TENANT", 1, "1", JAN, null, BomSubstitute.Status.RELEASED),
            rule("T1", "CAR", "WHEEL", "OTHER-PARENT", 1, "1", JAN, null, BomSubstitute.Status.RELEASED),
            rule("T1", "BIKE", "SEAT", "OTHER-COMPONENT", 1, "1", JAN, null, BomSubstitute.Status.RELEASED));
        assertTrue(selector.select("T1", "BIKE", "WHEEL", JUL, rules).isEmpty());
    }

    @Test void honorsInclusiveEffectiveDateBoundaries() {
        var rules = List.of(rule("T1", "BIKE", "WHEEL", "TEMP", 1, "1",
            JAN, LocalDate.of(2026, 6, 30), BomSubstitute.Status.RELEASED));
        assertTrue(selector.select("T1", "BIKE", "WHEEL", LocalDate.of(2026, 6, 30), rules).isPresent());
        assertTrue(selector.select("T1", "BIKE", "WHEEL", JUL, rules).isEmpty());
    }

    @Test void rejectsAmbiguousBestPriorityInsteadOfChoosingArbitrarily() {
        var rules = List.of(
            rule("T1", "BIKE", "WHEEL", "A", 5, "1", JAN, null, BomSubstitute.Status.RELEASED),
            rule("T1", "BIKE", "WHEEL", "B", 5, "2", JAN, null, BomSubstitute.Status.RELEASED),
            rule("T1", "BIKE", "WHEEL", "C", 10, "1", JAN, null, BomSubstitute.Status.RELEASED));
        assertThrows(IllegalStateException.class,
            () -> selector.select("T1", "BIKE", "WHEEL", JUL, rules));
    }

    @Test void convertsRequiredQuantityByPositiveRatio() {
        var rule = rule("T1", "BIKE", "WHEEL", "WHEEL-A", 1, "1.25", JAN, null,
            BomSubstitute.Status.RELEASED);
        assertEquals(0, new BigDecimal("12.500").compareTo(selector.convertRequiredQuantity(
            new BigDecimal("10.000"), rule)));
    }

    @Test void validatesRatioPrioritySelfSubstitutionAndDateRange() {
        assertThrows(IllegalArgumentException.class, () -> rule("T1", "BIKE", "WHEEL", "A", 0,
            "1", JAN, null, BomSubstitute.Status.RELEASED));
        assertThrows(IllegalArgumentException.class, () -> rule("T1", "BIKE", "WHEEL", "A", 1,
            "0", JAN, null, BomSubstitute.Status.RELEASED));
        assertThrows(IllegalArgumentException.class, () -> rule("T1", "BIKE", "WHEEL", "WHEEL", 1,
            "1", JAN, null, BomSubstitute.Status.RELEASED));
        assertThrows(IllegalArgumentException.class, () -> rule("T1", "BIKE", "WHEEL", "A", 1,
            "1", JUL, JAN, BomSubstitute.Status.RELEASED));
    }

    @Test void rejectsNegativeRequiredQuantity() {
        var rule = rule("T1", "BIKE", "WHEEL", "A", 1, "1", JAN, null,
            BomSubstitute.Status.RELEASED);
        assertThrows(IllegalArgumentException.class,
            () -> selector.convertRequiredQuantity(new BigDecimal("-1"), rule));
    }

    private static BomSubstitute rule(String tenant, String parent, String component, String substitute,
                                      int priority, String ratio, LocalDate from, LocalDate to,
                                      BomSubstitute.Status status) {
        return new BomSubstitute(tenant, parent, component, substitute, priority,
            new BigDecimal(ratio), from, to, status);
    }
}
