package com.mom.manufacturing.bom;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Explodes a BOM snapshot recursively and consolidates purchased/leaf materials. */
public final class MultiLevelBomExploder {
    public List<BomRequirement> explode(String rootMaterialCode, BigDecimal productionQuantity,
                                         Collection<BomStructureLine> structure, int scale) {
        String root = requireText(rootMaterialCode, "rootMaterialCode");
        Objects.requireNonNull(productionQuantity, "productionQuantity");
        Objects.requireNonNull(structure, "structure");
        if (productionQuantity.signum() <= 0) throw new IllegalArgumentException("productionQuantity must be positive");
        if (scale < 0 || scale > 12) throw new IllegalArgumentException("scale must be between 0 and 12");
        Map<String, List<BomStructureLine>> children = new LinkedHashMap<>();
        for (BomStructureLine line : structure) {
            Objects.requireNonNull(line, "BOM structure line");
            children.computeIfAbsent(line.parentMaterialCode(), ignored -> new ArrayList<>()).add(line);
        }
        Map<String, BomRequirement> requirements = new LinkedHashMap<>();
        Deque<String> path = new ArrayDeque<>();
        explodeNode(root, productionQuantity, productionQuantity, children, requirements, path, scale);
        return List.copyOf(requirements.values());
    }

    private void explodeNode(String parent, BigDecimal parentQuantity, BigDecimal rootProductionQuantity,
                             Map<String, List<BomStructureLine>> children,
                             Map<String, BomRequirement> requirements,
                             Deque<String> path, int scale) {
        if (path.contains(parent)) {
            List<String> cycle = new ArrayList<>(path);
            cycle.add(parent);
            throw new IllegalArgumentException("BOM cycle detected: " + String.join(" -> ", cycle));
        }
        List<BomStructureLine> lines = children.get(parent);
        if (lines == null || lines.isEmpty()) return;
        path.addLast(parent);
        for (BomStructureLine line : lines) {
            BigDecimal netPerParent = line.quantityPerParent()
                .divide(BigDecimal.ONE.subtract(line.scrapRate()), scale + 12, RoundingMode.HALF_UP);
            BigDecimal componentQuantity = parentQuantity.multiply(netPerParent);
            List<BomStructureLine> nested = children.get(line.componentMaterialCode());
            if (nested == null || nested.isEmpty()) {
                BigDecimal rounded = componentQuantity.setScale(scale, RoundingMode.CEILING);
                BigDecimal perRootUnit = componentQuantity.divide(rootProductionQuantity, scale + 12, RoundingMode.HALF_UP);
                BomRequirement previous = requirements.get(line.componentMaterialCode());
                if (previous != null) {
                    if (!previous.unit().equals(line.unit()))
                        throw new IllegalArgumentException("Conflicting units for material " + line.componentMaterialCode());
                    requirements.put(line.componentMaterialCode(), new BomRequirement(
                        line.componentMaterialCode(), line.unit(), previous.perUnit().add(perRootUnit),
                        previous.requiredQuantity().add(rounded).setScale(scale, RoundingMode.CEILING)));
                } else {
                    requirements.put(line.componentMaterialCode(), new BomRequirement(
                        line.componentMaterialCode(), line.unit(), perRootUnit, rounded));
                }
            } else {
                explodeNode(line.componentMaterialCode(), componentQuantity, rootProductionQuantity, children, requirements, path, scale);
            }
        }
        path.removeLast();
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }
}
