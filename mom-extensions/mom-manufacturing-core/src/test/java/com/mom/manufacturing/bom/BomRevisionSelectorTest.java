package com.mom.manufacturing.bom;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BomRevisionSelectorTest {
    private final BomRevisionSelector selector = new BomRevisionSelector();
    private static final LocalDate JAN = LocalDate.of(2026, 1, 1);
    private static final LocalDate JUL = LocalDate.of(2026, 7, 1);

    @Test void selectsReleasedRevisionByTenantAndEffectiveDate() {
        var revisions = List.of(
            revision("T1", "BIKE", "A", JAN, LocalDate.of(2026, 6, 30), BomRevision.Status.RELEASED),
            revision("T1", "BIKE", "B", JUL, null, BomRevision.Status.RELEASED),
            revision("T2", "BIKE", "X", JAN, null, BomRevision.Status.RELEASED),
            revision("T1", "BIKE", "C", JAN, null, BomRevision.Status.DRAFT));
        assertEquals("A", selector.select("T1", "BIKE", LocalDate.of(2026, 4, 10), revisions).orElseThrow().revision());
        assertEquals("B", selector.select("T1", "BIKE", JUL, revisions).orElseThrow().revision());
        assertTrue(selector.select("T1", "BIKE", LocalDate.of(2025, 12, 31), revisions).isEmpty());
    }
    @Test void rejectsOverlappingReleasedRevisions() {
        var revisions = List.of(
            revision("T1", "BIKE", "A", JAN, JUL, BomRevision.Status.RELEASED),
            revision("T1", "BIKE", "B", JUL, null, BomRevision.Status.RELEASED));
        assertThrows(IllegalStateException.class, () -> selector.select("T1", "BIKE", JUL, revisions));
    }
    @Test void detectsNestedOverlapAgainstEarlierLongRunningRevision() {
        var revisions = List.of(
            revision("T1", "BIKE", "A", JAN, null, BomRevision.Status.RELEASED),
            revision("T1", "BIKE", "B", LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 30), BomRevision.Status.RELEASED),
            revision("T1", "BIKE", "C", LocalDate.of(2026, 5, 1), LocalDate.of(2026, 6, 30), BomRevision.Status.RELEASED));
        assertThrows(IllegalStateException.class, () -> selector.select("T1", "BIKE", JUL, revisions));
    }

    @Test void rejectsInvalidEffectiveRangeAndIgnoresOtherTenantOverlap() {
        assertThrows(IllegalArgumentException.class,
            () -> revision("T1", "BIKE", "A", JUL, JAN, BomRevision.Status.RELEASED));
        var revisions = List.of(
            revision("T1", "BIKE", "A", JAN, null, BomRevision.Status.RELEASED),
            revision("T2", "BIKE", "B", JAN, null, BomRevision.Status.RELEASED));
        assertEquals("A", selector.select("T1", "BIKE", JUL, revisions).orElseThrow().revision());
    }
    private static BomRevision revision(String tenant, String material, String rev,
                                        LocalDate from, LocalDate to, BomRevision.Status status) {
        return new BomRevision(tenant, material, rev, from, to, status);
    }
}
