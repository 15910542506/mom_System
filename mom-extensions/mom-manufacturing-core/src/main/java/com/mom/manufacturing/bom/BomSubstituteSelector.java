package com.mom.manufacturing.bom;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class BomSubstituteSelector {
    /** Lower priority numbers are preferred. No applicable rule means no substitution. */
    public Optional<BomSubstitute> select(String tenantId, String parentMaterialCode,
                                           String componentMaterialCode, LocalDate productionDate,
                                           Collection<BomSubstitute> substitutes) {
        String tenant = requireText(tenantId, "tenantId");
        String parent = requireText(parentMaterialCode, "parentMaterialCode");
        String component = requireText(componentMaterialCode, "componentMaterialCode");
        Objects.requireNonNull(productionDate, "productionDate");
        Objects.requireNonNull(substitutes, "substitutes");

        List<BomSubstitute> matches = new ArrayList<>();
        for (BomSubstitute candidate : substitutes) {
            Objects.requireNonNull(candidate, "substitute");
            if (candidate.tenantId().equals(tenant)
                && candidate.parentMaterialCode().equals(parent)
                && candidate.componentMaterialCode().equals(component)
                && candidate.effectiveOn(productionDate)) {
                matches.add(candidate);
            }
        }
        matches.sort(Comparator.comparingInt(BomSubstitute::priority));
        if (matches.isEmpty()) return Optional.empty();
        int bestPriority = matches.getFirst().priority();
        long samePriority = matches.stream().filter(s -> s.priority() == bestPriority).count();
        if (samePriority > 1)
            throw new IllegalStateException("Ambiguous released substitutes at priority " + bestPriority
                + " for " + tenant + "/" + parent + "/" + component);
        return Optional.of(matches.getFirst());
    }

    /** Converts required component quantity into substitute quantity using the rule's ratio. */
    public BigDecimal convertRequiredQuantity(BigDecimal componentRequired, BomSubstitute rule) {
        Objects.requireNonNull(componentRequired, "componentRequired");
        Objects.requireNonNull(rule, "rule");
        if (componentRequired.signum() < 0)
            throw new IllegalArgumentException("componentRequired must not be negative");
        return componentRequired.multiply(rule.conversionRatio());
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }
}
