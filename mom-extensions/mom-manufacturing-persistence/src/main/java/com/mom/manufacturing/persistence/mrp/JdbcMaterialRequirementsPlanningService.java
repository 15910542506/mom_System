package com.mom.manufacturing.persistence.mrp;

import com.mom.manufacturing.bom.BomRequirement;
import com.mom.manufacturing.bom.BomStructureLine;
import com.mom.manufacturing.bom.BomSubstitute;
import com.mom.manufacturing.bom.BomSubstituteSelector;
import com.mom.manufacturing.bom.MultiLevelBomExploder;
import com.mom.manufacturing.inventory.BomAvailabilityChecker;
import com.mom.manufacturing.inventory.InventoryPosition;
import com.mom.manufacturing.inventory.MaterialShortage;
import org.springframework.jdbc.core.JdbcTemplate;
import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Read-only multi-level MRP explosion, effective substitution and inventory netting. */
public final class JdbcMaterialRequirementsPlanningService {
    private final JdbcTemplate jdbc;
    private final MultiLevelBomExploder exploder=new MultiLevelBomExploder();
    private final BomSubstituteSelector substitutes=new BomSubstituteSelector();
    private final BomAvailabilityChecker availability=new BomAvailabilityChecker();

    public JdbcMaterialRequirementsPlanningService(DataSource ds) {
        jdbc=new JdbcTemplate(Objects.requireNonNull(ds,"dataSource"));
    }

    public MrpPlanningReceipt calculate(long tenantId,String rootMaterialCode,BigDecimal productionQuantity,
            LocalDate productionDate,int scale) {
        if(tenantId<=0)throw new IllegalArgumentException("tenantId must be positive");
        requireText(rootMaterialCode,64,"rootMaterialCode");
        Objects.requireNonNull(productionQuantity,"productionQuantity");
        Objects.requireNonNull(productionDate,"productionDate");
        if(productionQuantity.signum()<=0||productionQuantity.scale()>6||productionQuantity.precision()>20)
            throw new IllegalArgumentException("productionQuantity must be positive and fit DECIMAL(20,6)");
        if(scale<0||scale>6)throw new IllegalArgumentException("scale must be between 0 and 6");
        assertMaterialUnit(tenantId,rootMaterialCode,null);

        List<BomHeader> effective=jdbc.query("""
            SELECT id,parent_material_code,revision_no FROM mom_bom
             WHERE tenant_id=? AND bom_status='RELEASED' AND deleted=0
               AND effective_from<=? AND (effective_to IS NULL OR effective_to>=?)
             ORDER BY parent_material_code,revision_no DESC,id DESC
            """,(rs,n)->new BomHeader(rs.getLong("id"),rs.getString("parent_material_code"),rs.getInt("revision_no")),
            tenantId,productionDate,productionDate);
        Map<String,BomHeader> selected=new LinkedHashMap<>();
        for(BomHeader header:effective) {
            BomHeader previous=selected.get(header.parentMaterialCode);
            if(previous==null)selected.put(header.parentMaterialCode,header);
            else if(previous.revisionNo==header.revisionNo)
                throw new IllegalStateException("Multiple effective BOM revisions share the same revision number for "+header.parentMaterialCode);
        }
        if(!selected.containsKey(rootMaterialCode))
            throw new IllegalArgumentException("No released effective BOM exists for root material "+rootMaterialCode);

        List<BomStructureLine> structure=new ArrayList<>();
        List<BomSubstitute> effectiveSubstitutes=new ArrayList<>();
        for(BomHeader header:selected.values()) {
            List<BomLine> lines=jdbc.query("""
                SELECT id,component_material_code,required_quantity,unit_code,scrap_rate
                  FROM mom_bom_line WHERE tenant_id=? AND bom_id=? ORDER BY line_no,id
                """,(rs,n)->new BomLine(rs.getLong("id"),header.parentMaterialCode,rs.getString("component_material_code"),
                    rs.getBigDecimal("required_quantity"),rs.getString("unit_code"),rs.getBigDecimal("scrap_rate")),
                tenantId,header.id);
            for(BomLine line:lines) {
                assertMaterialUnit(tenantId,line.parentMaterialCode,null);
                assertMaterialUnit(tenantId,line.componentMaterialCode,line.unit);
                structure.add(new BomStructureLine(line.parentMaterialCode,line.componentMaterialCode,
                    line.requiredQuantity,line.unit,line.scrapRate));
                effectiveSubstitutes.addAll(jdbc.query("""
                    SELECT s.substitute_material_code,s.priority_no,s.conversion_ratio,s.effective_from,s.effective_to
                      FROM mom_bom_substitute s
                     WHERE s.tenant_id=? AND s.bom_line_id=? AND s.substitute_status='RELEASED'
                       AND s.effective_from<=? AND (s.effective_to IS NULL OR s.effective_to>=?)
                     ORDER BY s.priority_no,s.id
                    """,(rs,n)->new BomSubstitute(Long.toString(tenantId),header.parentMaterialCode,
                        line.componentMaterialCode,rs.getString("substitute_material_code"),rs.getInt("priority_no"),
                        rs.getBigDecimal("conversion_ratio"),rs.getDate("effective_from").toLocalDate(),
                        rs.getDate("effective_to")==null?null:rs.getDate("effective_to").toLocalDate(),BomSubstitute.Status.RELEASED),
                    tenantId,line.id,productionDate,productionDate));
            }
        }

        List<BomStructureLine> effectiveStructure=new ArrayList<>();
        List<MrpSubstitutionReceipt> traces=new ArrayList<>();
        for(BomStructureLine line:structure) {
            var selectedSubstitute=substitutes.select(Long.toString(tenantId),line.parentMaterialCode(),
                line.componentMaterialCode(),productionDate,effectiveSubstitutes);
            if(selectedSubstitute.isEmpty()) {
                effectiveStructure.add(line);
            } else {
                BomSubstitute rule=selectedSubstitute.get();
                BigDecimal plannedPerParent=line.quantityPerParent().multiply(rule.conversionRatio());
                assertMaterialUnit(tenantId,rule.substituteMaterialCode(),line.unit());
                effectiveStructure.add(new BomStructureLine(line.parentMaterialCode(),rule.substituteMaterialCode(),
                    plannedPerParent,line.unit(),line.scrapRate()));
                traces.add(new MrpSubstitutionReceipt(line.parentMaterialCode(),line.componentMaterialCode(),
                    rule.substituteMaterialCode(),rule.priority(),rule.conversionRatio(),line.quantityPerParent(),plannedPerParent));
            }
        }

        List<BomRequirement> requirements=exploder.explode(rootMaterialCode,productionQuantity,effectiveStructure,scale);
        List<InventoryPosition> positions=jdbc.query("""
            SELECT b.tenant_id,b.material_code,b.warehouse_code,m.base_unit,b.on_hand_quantity,
                   b.reserved_quantity,b.safety_stock_quantity
              FROM mom_inventory_balance b JOIN mom_material m
                ON m.tenant_id=b.tenant_id AND m.material_code=b.material_code
             WHERE b.tenant_id=? AND m.material_status='ENABLED' AND m.deleted=0
            """,(rs,n)->new InventoryPosition(Long.toString(rs.getLong("tenant_id")),rs.getString("material_code"),
                rs.getString("warehouse_code"),rs.getString("base_unit"),rs.getBigDecimal("on_hand_quantity"),
                rs.getBigDecimal("reserved_quantity"),rs.getBigDecimal("safety_stock_quantity")),tenantId);
        List<MaterialShortage> shortages=availability.findShortages(Long.toString(tenantId),requirements,positions);
        List<MrpPurchaseSuggestion> suggestions=shortages.stream().map(s->new MrpPurchaseSuggestion(
            s.materialCode(),s.unit(),s.shortageQuantity(),productionDate)).toList();
        return new MrpPlanningReceipt(tenantId,rootMaterialCode,productionQuantity,productionDate,
            requirements,shortages,traces,suggestions);
    }

    private void assertMaterialUnit(long tenantId,String code,String expectedUnit) {
        List<String> units=jdbc.query("""
            SELECT base_unit FROM mom_material
             WHERE tenant_id=? AND material_code=? AND material_status='ENABLED' AND deleted=0
            """,(rs,n)->rs.getString(1),tenantId,code);
        if(units.size()!=1)throw new IllegalArgumentException("Material is missing or disabled in authenticated tenant: "+code);
        if(expectedUnit!=null&&!expectedUnit.equals(units.get(0)))
            throw new IllegalArgumentException("BOM unit does not match material base unit for "+code);
    }
    private static void requireText(String value,int max,String field) {
        if(value==null||value.isBlank()||value.length()>max)throw new IllegalArgumentException(field+" is required and must not exceed "+max+" characters");
    }
    private record BomHeader(long id,String parentMaterialCode,int revisionNo){}
    private record BomLine(long id,String parentMaterialCode,String componentMaterialCode,BigDecimal requiredQuantity,String unit,BigDecimal scrapRate){}
}
