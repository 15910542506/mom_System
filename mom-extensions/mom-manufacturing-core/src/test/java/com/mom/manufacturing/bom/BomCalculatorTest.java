package com.mom.manufacturing.bom;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BomCalculatorTest {
    private final BomCalculator calculator = new BomCalculator();
    @Test void calculatesRequirementsIncludingScrapAndRoundsUp() {
        var result = calculator.calculate(List.of(new BomLine("AL-6061", new BigDecimal("4.2"), "kg", new BigDecimal("0.05"))), new BigDecimal("10"), 2);
        assertEquals(new BigDecimal("44.22"), result.get(0).requiredQuantity());
    }
    @Test void mergesRepeatedMaterialLines() {
        var result = calculator.calculate(List.of(
            new BomLine("BOLT", new BigDecimal("2"), "pcs", BigDecimal.ZERO),
            new BomLine("BOLT", new BigDecimal("3"), "pcs", BigDecimal.ZERO)), new BigDecimal("4"), 0);
        assertEquals(1, result.size());
        assertEquals(new BigDecimal("20"), result.get(0).requiredQuantity());
    }
    @Test void rejectsInconsistentUnits() {
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(List.of(
            new BomLine("MAT", BigDecimal.ONE, "kg", BigDecimal.ZERO),
            new BomLine("MAT", BigDecimal.ONE, "m", BigDecimal.ZERO)), BigDecimal.ONE, 2));
    }
    @Test void rejectsInvalidProductionQuantityAndScrap() {
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(List.of(), BigDecimal.ZERO, 2));
        assertThrows(IllegalArgumentException.class, () -> new BomLine("MAT", BigDecimal.ONE, "kg", BigDecimal.ONE));
    }
}
