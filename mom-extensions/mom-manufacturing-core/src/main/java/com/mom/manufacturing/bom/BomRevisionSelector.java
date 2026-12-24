package com.mom.manufacturing.bom;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class BomRevisionSelector {
    public Optional<BomRevision> select(String tenantId, String materialCode, LocalDate productionDate,
                                         Collection<BomRevision> revisions) {
        Objects.requireNonNull(productionDate, "productionDate");
        Objects.requireNonNull(revisions, "revisions");
        String tenant = requireText(tenantId, "tenantId");
        String material = requireText(materialCode, "materialCode");
        List<BomRevision> owned = new ArrayList<>();
        for (BomRevision revision : revisions) {
            Objects.requireNonNull(revision, "revision");
            if (revision.tenantId().equals(tenant) && revision.materialCode().equals(material)) owned.add(revision);
        }
        validateNoOverlaps(owned);
        List<BomRevision> matches = owned.stream().filter(r -> r.effectiveOn(productionDate))
            .sorted(Comparator.comparing(BomRevision::effectiveFrom).reversed()).toList();
        if (matches.size() > 1)
            throw new IllegalStateException("Multiple released BOM revisions effective for " + tenant + "/" + material);
        return matches.stream().findFirst();
    }
    private static void validateNoOverlaps(List<BomRevision> revisions) {
        List<BomRevision> released = revisions.stream().filter(r -> r.status() == BomRevision.Status.RELEASED)
            .sorted(Comparator.comparing(BomRevision::effectiveFrom)).toList();
        for (int i = 1; i < released.size(); i++) {
            BomRevision previous = released.get(i - 1), current = released.get(i);
            if (previous.effectiveTo() == null || !current.effectiveFrom().isAfter(previous.effectiveTo()))
                throw new IllegalStateException("Overlapping released BOM revisions: "
                    + previous.revision() + " and " + current.revision());
        }
    }
    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }
}
