package com.mom.manufacturing.bom;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class MultiLevelBomExploderTest {
    private final MultiLevelBomExploder exploder = new MultiLevelBomExploder();

    @Test void explodesNestedAssembliesAndConsolidatesSharedComponents() {
        var structure = List.of(
            line("BIKE", "FRAME", "1", "pcs", "0"),
            line("BIKE", "WHEEL_SET", "2", "set", "0"),
            line("FRAME", "BOLT", "4", "pcs", "0.05"),
            line("WHEEL_SET", "BOLT", "2", "pcs", "0"),
            line("WHEEL_SET", "TIRE", "2", "pcs", "0.10"));
        var result = exploder.explode("BIKE", new BigDecimal("10"), structure, 2);
        assertEquals(2, result.size());
        assertEquals(new BigDecimal("82.11"), result.get(0).requiredQuantity());
        assertEquals(new BigDecimal("44.45"), result.get(1).requiredQuantity());
        assertEquals("BOLT", result.get(0).materialCode());
        assertEquals("TIRE", result.get(1).materialCode());
    }

    @Test void detectsIndirectCycles() {
        var structure = List.of(line("A", "B", "1", "pcs", "0"), line("B", "A", "1", "pcs", "0"));
        var error = assertThrows(IllegalArgumentException.class,
            () -> exploder.explode("A", BigDecimal.ONE, structure, 2));
        assertTrue(error.getMessage().contains("A -> B -> A"));
    }

    @Test void rejectsInvalidRootAndQuantity() {
        assertThrows(IllegalArgumentException.class, () -> exploder.explode(" ", BigDecimal.ONE, List.of(), 2));
        assertThrows(IllegalArgumentException.class, () -> exploder.explode("A", BigDecimal.ZERO, List.of(), 2));
    }

    private static BomStructureLine line(String parent, String component, String qty, String unit, String scrap) {
        return new BomStructureLine(parent, component, new BigDecimal(qty), unit, new BigDecimal(scrap));
    }
}
