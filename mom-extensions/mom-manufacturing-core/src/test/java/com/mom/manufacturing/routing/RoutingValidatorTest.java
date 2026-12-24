package com.mom.manufacturing.routing;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RoutingValidatorTest {
    private final RoutingValidator validator = new RoutingValidator();
    @Test void sortsOperationsAndCalculatesLotMinutes() {
        var ops = List.of(
            new RoutingOperation(20, "WELD", "焊接", "WC-WELD", new BigDecimal("12")),
            new RoutingOperation(10, "CUT", "下料", "WC-CUT", new BigDecimal("4")));
        var sorted = validator.validate(ops);
        assertEquals(10, sorted.get(0).sequence());
        assertEquals(new BigDecimal("160"), validator.standardMinutes(ops, 10));
    }
    @Test void rejectsDuplicateSequenceAndEmptyRouting() {
        assertThrows(IllegalArgumentException.class, () -> validator.validate(List.of()));
        assertThrows(IllegalArgumentException.class, () -> validator.validate(List.of(
            new RoutingOperation(10,"CUT","下料","WC1",BigDecimal.ONE),
            new RoutingOperation(10,"WELD","焊接","WC2",BigDecimal.ONE))));
    }
}
