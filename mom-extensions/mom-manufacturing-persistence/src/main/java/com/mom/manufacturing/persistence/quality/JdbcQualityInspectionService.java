package com.mom.manufacturing.persistence.quality;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongSupplier;

/** Tenant-scoped sampling, acceptance evaluation and nonconformance disposition. */
public final class JdbcQualityInspectionService {
    private static final Set<String> INSPECTION_TYPES=Set.of("INCOMING","IN_PROCESS","FINAL");
    private static final Set<String> DISPOSITIONS=Set.of("REWORK","USE_AS_IS","REJECT","RETURN_TO_SUPPLIER");
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final LongSupplier ids;
    private final Clock clock;

    public JdbcQualityInspectionService(DataSource ds,LongSupplier ids,Clock clock) {
        jdbc=new JdbcTemplate(Objects.requireNonNull(ds,"dataSource"));
        tx=new TransactionTemplate(new DataSourceTransactionManager(ds));
        this.ids=Objects.requireNonNull(ids,"idSupplier");
        this.clock=Objects.requireNonNull(clock,"clock");
    }

    public List<QualityPlanReceipt> searchPlans(long tenantId,String keyword,String status,int limit) {
        requireTenant(tenantId);
        if(limit<1||limit>200)throw new IllegalArgumentException("limit must be between 1 and 200");
        StringBuilder sql=new StringBuilder("SELECT id FROM mom_quality_plan WHERE tenant_id=? AND deleted=0");
        List<Object> args=new ArrayList<>();args.add(tenantId);
        if(keyword!=null&&!keyword.isBlank()) {
            String pattern="%"+keyword.trim()+"%";
            sql.append(" AND (plan_code LIKE ? OR plan_name LIKE ? OR material_code LIKE ?)");
            args.add(pattern);args.add(pattern);args.add(pattern);
        }
        if(status!=null&&!status.isBlank()) { sql.append(" AND plan_status=?");args.add(status); }
        sql.append(" ORDER BY plan_code,revision_no DESC LIMIT ?");args.add(limit);
        List<Long> ids=jdbc.query(sql.toString(),(rs,n)->rs.getLong(1),args.toArray());
        return ids.stream().map(id->findPlan(tenantId,id)).toList();
    }

    public QualityPlanReceipt createPlanDraft(QualityPlanCommand c) {
        Objects.requireNonNull(c,"command");requireTenant(c.tenantId());
        requireText(c.planCode(),64,"planCode");requireText(c.planName(),160,"planName");
        requireText(c.materialCode(),64,"materialCode");requireText(c.inspectionType(),24,"inspectionType");
        if(!INSPECTION_TYPES.contains(c.inspectionType()))throw new IllegalArgumentException("Unsupported inspectionType");
        if(c.revisionNo()<=0||c.effectiveFrom()==null||
            (c.effectiveTo()!=null&&c.effectiveTo().isBefore(c.effectiveFrom())))
            throw new IllegalArgumentException("Invalid quality plan revision/effective date range");
        if(c.characteristics()==null||c.characteristics().isEmpty())
            throw new IllegalArgumentException("At least one quality characteristic is required");
        if(c.characteristics().stream().noneMatch(QualityPlanCommand.Characteristic::required))
            throw new IllegalArgumentException("At least one required characteristic is required");
        return tx.execute(status -> {
            Integer material=jdbc.queryForObject("""
                SELECT COUNT(*) FROM mom_material WHERE tenant_id=? AND material_code=?
                  AND material_status='ENABLED' AND deleted=0
                """,Integer.class,c.tenantId(),c.materialCode());
            if(material==null||material!=1)throw new IllegalArgumentException("Quality plan material is missing or disabled in authenticated tenant");
            long planId=nextId();
            jdbc.update("""
                INSERT INTO mom_quality_plan(id,tenant_id,plan_code,plan_name,material_code,inspection_type,
                  revision_no,plan_status,effective_from,effective_to,sampling_method,remark,deleted)
                VALUES (?,?,?,?,?,?,?,'DRAFT',?,?,?,?,0)
                """,planId,c.tenantId(),c.planCode(),c.planName(),c.materialCode(),c.inspectionType(),
                c.revisionNo(),c.effectiveFrom(),c.effectiveTo(),c.samplingMethod()==null?"FIXED_SAMPLE":c.samplingMethod(),c.remark());
            java.util.Set<String> codes=new java.util.HashSet<>();
            java.util.Set<Integer> sequences=new java.util.HashSet<>();
            for(QualityPlanCommand.Characteristic ch:c.characteristics()) {
                requireText(ch.code(),64,"characteristicCode");requireText(ch.name(),160,"characteristicName");
                if(!Set.of("VARIABLE","ATTRIBUTE").contains(ch.type())||ch.sampleSize()<=0||
                    ch.acceptanceNumber()<0||ch.acceptanceNumber()>=ch.sampleSize()||ch.sequenceNo()<=0||
                    !codes.add(ch.code())||!sequences.add(ch.sequenceNo()))
                    throw new IllegalArgumentException("Invalid or duplicate quality characteristic");
                if("VARIABLE".equals(ch.type())&&(ch.unitCode()==null||ch.unitCode().isBlank()||
                    (ch.lowerSpec()==null&&ch.upperSpec()==null)||
                    (ch.lowerSpec()!=null&&ch.upperSpec()!=null&&ch.lowerSpec().compareTo(ch.upperSpec())>0)))
                    throw new IllegalArgumentException("VARIABLE characteristic requires unit and valid specification bounds");
                if("ATTRIBUTE".equals(ch.type())&&(ch.lowerSpec()!=null||ch.upperSpec()!=null))
                    throw new IllegalArgumentException("ATTRIBUTE characteristic must not define numeric bounds");
                jdbc.update("""
                    INSERT INTO mom_quality_plan_characteristic(id,tenant_id,quality_plan_id,characteristic_code,
                      characteristic_name,characteristic_type,unit_code,lower_spec,upper_spec,sample_size,
                      acceptance_number,sequence_no,inspection_method,required_flag,remark)
                    VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                    """,nextId(),c.tenantId(),planId,ch.code(),ch.name(),ch.type(),ch.unitCode(),
                    ch.lowerSpec(),ch.upperSpec(),ch.sampleSize(),ch.acceptanceNumber(),ch.sequenceNo(),
                    ch.inspectionMethod(),ch.required()?1:0,ch.remark());
            }
            return findPlan(c.tenantId(),planId);
        });
    }

    public QualityPlanReceipt releasePlan(long tenantId,long planId) {
        requireTenant(tenantId);
        if(planId<=0)throw new IllegalArgumentException("planId must be positive");
        return tx.execute(status -> {
            QualityPlanReceipt plan=jdbc.queryForObject("""
                SELECT id,tenant_id,plan_code,plan_name,material_code,inspection_type,revision_no,plan_status,
                  effective_from,effective_to,sampling_method,remark
                 FROM mom_quality_plan WHERE tenant_id=? AND id=? AND deleted=0 FOR UPDATE
                """,(rs,n)->new QualityPlanReceipt(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getString(4),
                    rs.getString(5),rs.getString(6),rs.getInt(7),rs.getString(8),rs.getDate(9).toLocalDate(),
                    rs.getDate(10)==null?null:rs.getDate(10).toLocalDate(),rs.getString(11),rs.getString(12),List.of()),
                tenantId,planId);
            if(!"DRAFT".equals(plan.planStatus()))throw new IllegalStateException("Only DRAFT quality plans can be released");
            Integer required=jdbc.queryForObject("""
                SELECT COUNT(*) FROM mom_quality_plan_characteristic
                 WHERE tenant_id=? AND quality_plan_id=? AND required_flag=1
                """,Integer.class,tenantId,planId);
            if(required==null||required==0)throw new IllegalStateException("Quality plan requires at least one required characteristic");
            jdbc.update("UPDATE mom_quality_plan SET plan_status='RELEASED' WHERE tenant_id=? AND id=? AND plan_status='DRAFT'",
                tenantId,planId);
            return findPlan(tenantId,planId);
        });
    }

    public QualityPlanReceipt findPlan(long tenantId,long planId) {
        requireTenant(tenantId);
        PlanHeader header=jdbc.queryForObject("""
            SELECT id,tenant_id,plan_code,plan_name,material_code,inspection_type,revision_no,plan_status,
              effective_from,effective_to,sampling_method,remark
             FROM mom_quality_plan WHERE tenant_id=? AND id=? AND deleted=0
            """,(rs,n)->new PlanHeader(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getString(4),
                rs.getString(5),rs.getString(6),rs.getInt(7),rs.getString(8),rs.getDate(9).toLocalDate(),
                rs.getDate(10)==null?null:rs.getDate(10).toLocalDate(),rs.getString(11),rs.getString(12)),
            tenantId,planId);
        List<QualityPlanReceipt.Characteristic> chars=jdbc.query("""
            SELECT id,characteristic_code,characteristic_name,characteristic_type,unit_code,lower_spec,
              upper_spec,sample_size,acceptance_number,sequence_no,inspection_method,required_flag,remark
             FROM mom_quality_plan_characteristic WHERE tenant_id=? AND quality_plan_id=? ORDER BY sequence_no
            """,(rs,n)->new QualityPlanReceipt.Characteristic(rs.getLong(1),rs.getString(2),rs.getString(3),
                rs.getString(4),rs.getString(5),rs.getBigDecimal(6),rs.getBigDecimal(7),rs.getInt(8),
                rs.getInt(9),rs.getInt(10),rs.getString(11),rs.getInt(12)==1,rs.getString(13)),tenantId,planId);
        return new QualityPlanReceipt(header.id,header.tenantId,header.code,header.name,header.materialCode,
            header.inspectionType,header.revision,header.status,header.effectiveFrom,header.effectiveTo,
            header.samplingMethod,header.remark,chars);
    }

    public InspectionLotReceipt createLot(InspectionLotCommand c) {
        Objects.requireNonNull(c,"command");
        if(!INSPECTION_TYPES.contains(c.inspectionType()))throw new IllegalArgumentException("Unsupported inspectionType");
        if(!Set.of("WORK_ORDER_OPERATION").contains(c.sourceDocumentType()))
            throw new IllegalArgumentException("Unsupported sourceDocumentType");
        return tx.execute(status -> {
            Plan plan=jdbc.queryForObject("""
                SELECT material_code,inspection_type,plan_status,effective_from,effective_to
                  FROM mom_quality_plan WHERE tenant_id=? AND id=? AND deleted=0 FOR UPDATE
                """,(rs,n)->new Plan(rs.getString(1),rs.getString(2),rs.getString(3),
                    rs.getDate(4).toLocalDate(),rs.getDate(5)==null?null:rs.getDate(5).toLocalDate()),
                c.tenantId(),c.qualityPlanId());
            var today=java.time.LocalDate.now(clock);
            if(!"RELEASED".equals(plan.status)||!c.materialCode().equals(plan.materialCode)||
                !c.inspectionType().equals(plan.inspectionType)||today.isBefore(plan.effectiveFrom)||
                (plan.effectiveTo!=null&&today.isAfter(plan.effectiveTo)))
                throw new IllegalArgumentException("Quality plan is not released/effective for this material and inspection type");
            Integer material=jdbc.queryForObject("SELECT COUNT(*) FROM mom_material WHERE tenant_id=? AND material_code=? AND material_status='ENABLED' AND deleted=0",
                Integer.class,c.tenantId(),c.materialCode());
            if(material==null||material!=1)throw new IllegalArgumentException("Inspection material is missing or disabled in authenticated tenant");
            validateWorkOrderSource(c);
            if(c.warehouseCode()!=null) {
                Integer warehouse=jdbc.queryForObject("SELECT COUNT(*) FROM mom_warehouse WHERE tenant_id=? AND warehouse_code=? AND warehouse_status='ENABLED' AND deleted=0",
                    Integer.class,c.tenantId(),c.warehouseCode());
                if(warehouse==null||warehouse!=1)throw new IllegalArgumentException("Warehouse is missing or disabled in authenticated tenant");
            }
            Integer characteristics=jdbc.queryForObject("SELECT COUNT(*) FROM mom_quality_plan_characteristic WHERE tenant_id=? AND quality_plan_id=? AND required_flag=1",
                Integer.class,c.tenantId(),c.qualityPlanId());
            if(characteristics==null||characteristics==0)throw new IllegalStateException("Released quality plan has no required characteristics");
            long id=nextId();
            jdbc.update("""
                INSERT INTO mom_inspection_lot(id,tenant_id,lot_no,quality_plan_id,inspection_type,source_document_type,
                  source_document_no,source_document_line_id,material_code,warehouse_code,batch_no,inspection_quantity,
                  inspected_quantity,passed_quantity,failed_quantity,lot_status,opened_by,opened_at,remark)
                VALUES (?,?,?,?,?,?,?,?,?,?,?, ?,0,0,0,'OPEN',?,?,?)
                """,id,c.tenantId(),c.lotNo(),c.qualityPlanId(),c.inspectionType(),c.sourceDocumentType(),
                c.sourceDocumentNo(),c.sourceDocumentLineId(),c.materialCode(),c.warehouseCode(),c.batchNo(),
                c.inspectionQuantity(),c.openedBy(),Timestamp.from(clock.instant()),c.remark());
            insertLotTraceEvent(c.tenantId(),id,"QUALITY_LOT_OPENED",c.openedBy(),Timestamp.from(clock.instant()),"Inspection lot "+c.lotNo()+" opened");
            return findLot(c.tenantId(),c.lotNo());
        });
    }

    public InspectionLotReceipt recordResult(InspectionResultCommand c) {
        Objects.requireNonNull(c,"command");
        return tx.execute(status -> {
            LotHeader lot=lockLot(c.tenantId(),c.lotNo());
            if(!Set.of("OPEN","IN_PROGRESS").contains(lot.status))
                throw new IllegalStateException("Inspection lot is not open for sampling");
            Characteristic ch=jdbc.queryForObject("""
                SELECT id,characteristic_name,characteristic_type,lower_spec,upper_spec,sample_size,acceptance_number,required_flag
                  FROM mom_quality_plan_characteristic
                 WHERE tenant_id=? AND quality_plan_id=? AND characteristic_code=?
                """,(rs,n)->new Characteristic(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getBigDecimal(4),
                    rs.getBigDecimal(5),rs.getInt(6),rs.getInt(7),rs.getInt(8)),c.tenantId(),lot.planId,c.characteristicCode());
            if(ch.requiredFlag!=1)throw new IllegalArgumentException("Optional characteristics are not supported by this sampling endpoint");
            if(c.sampleNo()>ch.sampleSize)throw new IllegalArgumentException("sampleNo exceeds characteristic sampleSize");
            String result;
            if("VARIABLE".equals(ch.type)) {
                if(c.measuredValue()==null||c.attributeResult()!=null)
                    throw new IllegalArgumentException("VARIABLE characteristic requires measuredValue only");
                boolean below=ch.lowerSpec!=null&&c.measuredValue().compareTo(ch.lowerSpec)<0;
                boolean above=ch.upperSpec!=null&&c.measuredValue().compareTo(ch.upperSpec)>0;
                result=below||above?"FAIL":"PASS";
            } else if("ATTRIBUTE".equals(ch.type)) {
                if(c.measuredValue()!=null||c.attributeResult()==null)
                    throw new IllegalArgumentException("ATTRIBUTE characteristic requires attributeResult only");
                result=c.attributeResult();
            } else throw new IllegalStateException("Unknown characteristic type");
            long resultId=nextId();
            jdbc.update("""
                INSERT INTO mom_inspection_result(id,tenant_id,inspection_lot_id,characteristic_id,sample_no,
                  measured_value,attribute_result,result_status,inspector_user_id,inspected_at,remark)
                VALUES (?,?,?,?,?,?,?,?,?,?,?)
                """,resultId,c.tenantId(),lot.id,ch.id,c.sampleNo(),c.measuredValue(),c.attributeResult(),result,
                c.inspectorUserId(),Timestamp.valueOf(c.inspectedAt()),c.remark());
            insertLotTraceEvent(c.tenantId(),lot.id,"QUALITY_RESULT_RECORDED",c.inspectorUserId(),
                Timestamp.valueOf(c.inspectedAt()),"Characteristic "+c.characteristicCode()+" sample "+c.sampleNo()+" "+result);
            Integer total=jdbc.queryForObject("SELECT COUNT(*) FROM mom_inspection_result WHERE tenant_id=? AND inspection_lot_id=?",
                Integer.class,c.tenantId(),lot.id);
            jdbc.update("UPDATE mom_inspection_lot SET lot_status='IN_PROGRESS',inspected_quantity=? WHERE tenant_id=? AND id=?",
                total==null?0:total,c.tenantId(),lot.id);
            Integer incomplete=jdbc.queryForObject("""
                SELECT COUNT(*) FROM mom_quality_plan_characteristic c
                 WHERE c.tenant_id=? AND c.quality_plan_id=? AND c.required_flag=1
                   AND (SELECT COUNT(*) FROM mom_inspection_result r WHERE r.tenant_id=c.tenant_id
                     AND r.inspection_lot_id=? AND r.characteristic_id=c.id)<c.sample_size
                """,Integer.class,c.tenantId(),lot.planId,lot.id);
            if(incomplete==null||incomplete==0) {
                Integer failedCharacteristics=jdbc.queryForObject("""
                    SELECT COUNT(*) FROM mom_quality_plan_characteristic c
                     WHERE c.tenant_id=? AND c.quality_plan_id=? AND c.required_flag=1
                       AND (SELECT COUNT(*) FROM mom_inspection_result r WHERE r.tenant_id=c.tenant_id
                         AND r.inspection_lot_id=? AND r.characteristic_id=c.id AND r.result_status='FAIL')>c.acceptance_number
                    """,Integer.class,c.tenantId(),lot.planId,lot.id);
                boolean failed=failedCharacteristics!=null&&failedCharacteristics>0;
                jdbc.update("""
                    UPDATE mom_inspection_lot SET lot_status=?,passed_quantity=?,failed_quantity=?
                     WHERE tenant_id=? AND id=?
                    """,failed?"FAILED":"PASSED",failed?BigDecimal.ZERO:lot.quantity,
                    failed?lot.quantity:BigDecimal.ZERO,c.tenantId(),lot.id);
                if(failed)createNonconformance(c.tenantId(),lot.id,lot.quantity,c.inspectorUserId());
            }
            return findLot(c.tenantId(),c.lotNo());
        });
    }

    public InspectionLotReceipt findLot(long tenantId,String lotNo) {
        requireTenant(tenantId);requireText(lotNo,64,"lotNo");
        try {
            LotHeader lot=jdbc.queryForObject("""
                SELECT id,quality_plan_id,inspection_type,source_document_type,source_document_no,source_document_line_id,
                  material_code,batch_no,inspection_quantity,inspected_quantity,passed_quantity,failed_quantity,lot_status,opened_at
                 FROM mom_inspection_lot WHERE tenant_id=? AND lot_no=?
                """,(rs,n)->new LotHeader(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getString(4),rs.getString(5),
                    nullableLong(rs,6),rs.getString(7),rs.getString(8),rs.getBigDecimal(9),rs.getInt(10),rs.getBigDecimal(11),
                    rs.getBigDecimal(12),rs.getString(13),rs.getTimestamp(14).toLocalDateTime()),tenantId,lotNo);
            List<InspectionResultReceipt> results=jdbc.query("""
                SELECT r.id,r.sample_no,c.characteristic_code,c.characteristic_name,r.measured_value,r.attribute_result,
                  r.result_status,r.inspector_user_id,r.inspected_at,r.remark
                 FROM mom_inspection_result r JOIN mom_quality_plan_characteristic c
                   ON c.tenant_id=r.tenant_id AND c.id=r.characteristic_id
                 WHERE r.tenant_id=? AND r.inspection_lot_id=? ORDER BY c.sequence_no,r.sample_no
                """,(rs,n)->new InspectionResultReceipt(rs.getLong(1),rs.getInt(2),rs.getString(3),rs.getString(4),
                    rs.getBigDecimal(5),rs.getString(6),rs.getString(7),rs.getLong(8),rs.getTimestamp(9).toLocalDateTime(),
                    rs.getString(10)),tenantId,lot.id);
            List<String> ncrs=jdbc.query("SELECT ncr_no FROM mom_nonconformance WHERE tenant_id=? AND inspection_lot_id=? ORDER BY id",
                (rs,n)->rs.getString(1),tenantId,lot.id);
            return new InspectionLotReceipt(lot.id,tenantId,lotNo,lot.planId,lot.inspectionType,lot.sourceType,
                lot.sourceNo,lot.sourceLineId,lot.materialCode,lot.batchNo,lot.quantity,lot.inspected,lot.passed,
                lot.failed,lot.status,lot.openedAt,ncrs.isEmpty()?null:ncrs.get(0),results);
        } catch(EmptyResultDataAccessException ex) { return null; }
    }

    public NonconformanceReceipt changeDisposition(long tenantId,String ncrNo,String disposition,long actor,String reason) {
        requireTenant(tenantId);requireText(ncrNo,64,"ncrNo");requireText(reason,500,"reason");
        if(!DISPOSITIONS.contains(disposition))throw new IllegalArgumentException("Unsupported nonconformance disposition");
        if(actor<=0)throw new IllegalArgumentException("actorUserId must be positive");
        return tx.execute(status -> {
            NcrHeader n=lockNcr(tenantId,ncrNo);
            if("CLOSED".equals(n.status))throw new IllegalStateException("Closed nonconformance cannot be changed");
            if(disposition.equals(n.disposition))return findNcr(tenantId,ncrNo);
            jdbc.update("""
                UPDATE mom_nonconformance SET disposition=?,ncr_status='DISPOSITIONED',
                  disposition_by=?,disposition_at=? WHERE tenant_id=? AND id=?
                """,disposition,actor,Timestamp.from(clock.instant()),tenantId,n.id);
            jdbc.update("""
                INSERT INTO mom_quality_disposition_history(id,tenant_id,nonconformance_id,previous_disposition,
                  new_disposition,actor_user_id,action_at,reason) VALUES (?,?,?,?,?,?,?,?)
                """,nextId(),tenantId,n.id,n.disposition,disposition,actor,Timestamp.from(clock.instant()),reason);
            if("REWORK".equals(disposition)) createReworkWorkOrder(tenantId,n.id);
            insertNcrTraceEvent(tenantId,n.id,"NCR_DISPOSITIONED",actor,Timestamp.from(clock.instant()),
                "NCR disposition changed to "+disposition);
            return findNcr(tenantId,ncrNo);
        });
    }

    public NonconformanceReceipt closeNcr(long tenantId,String ncrNo,long actor) {
        requireTenant(tenantId);requireText(ncrNo,64,"ncrNo");
        if(actor<=0)throw new IllegalArgumentException("actorUserId must be positive");
        return tx.execute(status -> {
            NcrHeader n=lockNcr(tenantId,ncrNo);
            if(!"DISPOSITIONED".equals(n.status)||"PENDING".equals(n.disposition))
                throw new IllegalStateException("Nonconformance must have a disposition before closure");
            if("REWORK".equals(n.disposition)) {
                Integer verified=jdbc.queryForObject("""
                    SELECT COUNT(*) FROM mom_work_order rw
                     WHERE rw.tenant_id=? AND rw.rework_source_ncr_id=? AND rw.work_order_type='REWORK'
                       AND rw.work_order_status='COMPLETED'
                       AND rw.completed_quantity>=rw.planned_quantity
                       AND EXISTS (
                         SELECT 1 FROM mom_inspection_lot il
                          WHERE il.tenant_id=rw.tenant_id
                            AND il.source_document_type='WORK_ORDER_OPERATION'
                            AND il.source_document_no=rw.work_order_no
                            AND il.material_code=rw.product_material_code
                            AND il.inspection_type='FINAL' AND il.lot_status='PASSED'
                            AND il.passed_quantity>=rw.planned_quantity
                       )
                    """,Integer.class,tenantId,n.id);
                if(verified==null||verified!=1)
                    throw new IllegalStateException("Rework NCR requires a completed rework work order and a passed final reinspection covering the rework quantity");
            }
            jdbc.update("UPDATE mom_nonconformance SET ncr_status='CLOSED',closed_by=?,closed_at=? WHERE tenant_id=? AND id=?",
                actor,Timestamp.from(clock.instant()),tenantId,n.id);
            insertNcrTraceEvent(tenantId,n.id,"NCR_CLOSED",actor,Timestamp.from(clock.instant()),"NCR closed");
            return findNcr(tenantId,ncrNo);
        });
    }

    public NonconformanceReceipt findNcr(long tenantId,String ncrNo) {
        requireTenant(tenantId);requireText(ncrNo,64,"ncrNo");
        try{return jdbc.queryForObject("""
            SELECT n.id,n.tenant_id,n.ncr_no,l.lot_no,n.defect_code,n.severity,n.defect_quantity,n.disposition,
              n.ncr_status,n.opened_at,n.disposition_at,n.closed_at,n.remark,rw.work_order_no
             FROM mom_nonconformance n JOIN mom_inspection_lot l ON l.tenant_id=n.tenant_id AND l.id=n.inspection_lot_id
             LEFT JOIN mom_work_order rw ON rw.tenant_id=n.tenant_id AND rw.rework_source_ncr_id=n.id
             WHERE n.tenant_id=? AND n.ncr_no=?
            """,(rs,n)->new NonconformanceReceipt(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getString(4),
                rs.getString(5),rs.getString(6),rs.getBigDecimal(7),rs.getString(8),rs.getString(9),
                rs.getTimestamp(10).toLocalDateTime(),rs.getTimestamp(11)==null?null:rs.getTimestamp(11).toLocalDateTime(),
                rs.getTimestamp(12)==null?null:rs.getTimestamp(12).toLocalDateTime(),rs.getString(13),rs.getString(14)),tenantId,ncrNo);}
        catch(EmptyResultDataAccessException ex){return null;}
    }

    private void createReworkWorkOrder(long tenant,long ncrId) {
        Integer existing=jdbc.queryForObject("""
            SELECT COUNT(*) FROM mom_work_order WHERE tenant_id=? AND rework_source_ncr_id=?
            """,Integer.class,tenant,ncrId);
        if(existing!=null&&existing>0)return;
        ReworkSource source=jdbc.queryForObject("""
            SELECT n.defect_quantity,l.source_document_no,l.source_document_line_id,
                   COALESCE(l.batch_no,w.lot_no),w.id,w.production_order_id,w.product_material_code,
                   w.assigned_team_code,w.remark,o.operation_no,w.work_order_status
              FROM mom_nonconformance n
              JOIN mom_inspection_lot l ON l.tenant_id=n.tenant_id AND l.id=n.inspection_lot_id
              JOIN mom_work_order w ON w.tenant_id=l.tenant_id AND w.work_order_no=l.source_document_no
              JOIN mom_work_order_operation o ON o.tenant_id=l.tenant_id AND o.work_order_id=w.id
                   AND o.id=l.source_document_line_id
             WHERE n.tenant_id=? AND n.id=? FOR UPDATE
            """,(rs,n)->new ReworkSource(rs.getBigDecimal(1),rs.getString(2),rs.getLong(3),
                rs.getString(4),rs.getLong(5),rs.getLong(6),rs.getString(7),rs.getString(8),
                rs.getString(9),rs.getInt(10),rs.getString(11)),tenant,ncrId);
        if("CANCELLED".equals(source.parentStatus))
            throw new IllegalStateException("Cannot create rework for a cancelled source work order");
        List<ReworkOperation> operations=jdbc.query("""
            SELECT routing_operation_id,operation_no,operation_code,operation_name,work_center_code,
                   standard_setup_minutes,standard_run_minutes
              FROM mom_work_order_operation
             WHERE tenant_id=? AND work_order_id=? AND operation_no>=?
             ORDER BY operation_no
            """,(rs,n)->new ReworkOperation((Long)rs.getObject(1),rs.getInt(2),rs.getString(3),
                rs.getString(4),rs.getString(5),rs.getBigDecimal(6),rs.getBigDecimal(7)),
            tenant,source.parentWorkOrderId,source.failedOperationNo);
        if(operations.isEmpty())throw new IllegalStateException("Source work order has no reworkable routing operations");
        long reworkId=nextId();
        String reworkNo="RW-"+ncrId;
        jdbc.update("""
            INSERT INTO mom_work_order
              (id,tenant_id,work_order_no,work_order_type,production_order_id,parent_work_order_id,
               rework_source_ncr_id,product_material_code,planned_quantity,completed_quantity,scrapped_quantity,
               work_order_status,lot_no,planned_start_at,assigned_team_code,remark,deleted)
            VALUES (?,?,?,'REWORK',?,?,?, ?,?,0,0,'CREATED',?,?,?, ?,0)
            """,reworkId,tenant,reworkNo,source.productionOrderId,source.parentWorkOrderId,ncrId,
                source.productCode,source.defectQuantity,source.lotNo,Timestamp.from(clock.instant()),
                source.assignedTeam,"NCR "+ncrId+" rework: "+source.parentRemark);
        for(ReworkOperation op:operations) {
            jdbc.update("""
                INSERT INTO mom_work_order_operation
                  (id,tenant_id,work_order_id,routing_operation_id,operation_no,operation_code,operation_name,
                   work_center_code,standard_setup_minutes,standard_run_minutes,planned_quantity,
                   completed_quantity,scrapped_quantity,operation_status)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,0,0,'PENDING')
                """,nextId(),tenant,reworkId,op.routingOperationId,op.operationNo,op.operationCode,
                    op.operationName,op.workCenterCode,op.setupMinutes,op.runMinutes,source.defectQuantity);
        }
    }

    private void insertNcrTraceEvent(long tenantId,long ncrId,String eventType,long actor,Timestamp at,String summary) {
        Long lotId=jdbc.queryForObject("SELECT inspection_lot_id FROM mom_nonconformance WHERE tenant_id=? AND id=?",
            Long.class,tenantId,ncrId);
        if(lotId!=null)insertLotTraceEvent(tenantId,lotId,eventType,actor,at,summary);
    }

    private void insertLotTraceEvent(long tenantId,long lotId,String eventType,long actor,Timestamp at,String summary) {
        long eventId=nextId();
        Integer inserted=jdbc.update("""
            INSERT INTO mom_production_trace_event(id,tenant_id,event_no,event_type,work_order_id,
              work_order_operation_id,work_report_id,actor_user_id,event_at,event_summary)
            SELECT ?,l.tenant_id,?,?,w.id,o.id,NULL,?,?,?
              FROM mom_inspection_lot l
              JOIN mom_work_order w ON w.tenant_id=l.tenant_id AND w.work_order_no=l.source_document_no
              JOIN mom_work_order_operation o ON o.tenant_id=l.tenant_id AND o.work_order_id=w.id
                   AND o.id=l.source_document_line_id
             WHERE l.tenant_id=? AND l.id=? AND l.source_document_type='WORK_ORDER_OPERATION'
            """,eventId,"TRC-"+eventId,eventType,actor,at,summary,tenantId,lotId);
        if(inserted!=1)throw new IllegalStateException("Unable to append quality event to production genealogy");
    }

    private void validateWorkOrderSource(InspectionLotCommand c) {
        Integer count=jdbc.queryForObject("""
            SELECT COUNT(*) FROM mom_work_order_operation o JOIN mom_work_order w
              ON w.tenant_id=o.tenant_id AND w.id=o.work_order_id
             WHERE o.tenant_id=? AND o.id=? AND w.work_order_no=? AND w.product_material_code=?
            """,Integer.class,c.tenantId(),c.sourceDocumentLineId(),c.sourceDocumentNo(),c.materialCode());
        if(count==null||count!=1)throw new IllegalArgumentException("Work order operation source does not match material and tenant");
    }
    private void createNonconformance(long tenant,long lotId,BigDecimal qty,long actor) {
        long id=nextId();
        jdbc.update("""
            INSERT INTO mom_nonconformance(id,tenant_id,ncr_no,inspection_lot_id,defect_code,severity,defect_quantity,
              disposition,ncr_status,opened_by,opened_at,remark)
            VALUES (?,?,?,?,?,'MAJOR',?,'PENDING','OPEN',?,?,?)
            """,id,tenant,"NCR-"+id,lotId,"INSPECTION_SAMPLE_FAILURE",qty,actor,Timestamp.from(clock.instant()),
            "Inspection acceptance criteria failed");
    }
    private LotHeader lockLot(long tenant,String no) {
        try{return jdbc.queryForObject("""
            SELECT id,quality_plan_id,inspection_quantity,lot_status FROM mom_inspection_lot
             WHERE tenant_id=? AND lot_no=? FOR UPDATE
            """,(rs,n)->new LotHeader(rs.getLong(1),rs.getLong(2),null,null,null,null,null,null,
                rs.getBigDecimal(3),0,BigDecimal.ZERO,BigDecimal.ZERO,rs.getString(4),null),tenant,no);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Inspection lot does not exist in authenticated tenant");}
    }
    private NcrHeader lockNcr(long tenant,String no) {
        try{return jdbc.queryForObject("SELECT id,disposition,ncr_status FROM mom_nonconformance WHERE tenant_id=? AND ncr_no=? FOR UPDATE",
            (rs,n)->new NcrHeader(rs.getLong(1),rs.getString(2),rs.getString(3)),tenant,no);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Nonconformance does not exist in authenticated tenant");}
    }
    private long nextId(){long id=ids.getAsLong();if(id<=0)throw new IllegalStateException("ID supplier must return a positive ID");return id;}
    private static Long nullableLong(java.sql.ResultSet rs,int index)throws java.sql.SQLException{long v=rs.getLong(index);return rs.wasNull()?null:v;}
    private static void requireTenant(long id){if(id<=0)throw new IllegalArgumentException("tenantId must be positive");}
    private static void requireText(String v,int max,String f){if(v==null||v.isBlank()||v.length()>max)throw new IllegalArgumentException(f+" is required and must not exceed "+max+" characters");}
    private record PlanHeader(long id,long tenantId,String code,String name,String materialCode,
        String inspectionType,int revision,String status,java.time.LocalDate effectiveFrom,
        java.time.LocalDate effectiveTo,String samplingMethod,String remark){}
    private record Plan(String materialCode,String inspectionType,String status,java.time.LocalDate effectiveFrom,java.time.LocalDate effectiveTo){}
    private record Characteristic(long id,String name,String type,BigDecimal lowerSpec,BigDecimal upperSpec,int sampleSize,int acceptanceNumber,int requiredFlag){}
    private record LotHeader(long id,long planId,String inspectionType,String sourceType,String sourceNo,Long sourceLineId,
        String materialCode,String batchNo,BigDecimal quantity,int inspected,BigDecimal passed,BigDecimal failed,String status,
        java.time.LocalDateTime openedAt){}
    private record NcrHeader(long id,String disposition,String status){}
    private record ReworkSource(BigDecimal defectQuantity,String sourceWorkOrderNo,long sourceOperationId,
        String lotNo,long parentWorkOrderId,long productionOrderId,String productCode,String assignedTeam,
        String parentRemark,int failedOperationNo,String parentStatus){}
    private record ReworkOperation(Long routingOperationId,int operationNo,String operationCode,
        String operationName,String workCenterCode,BigDecimal setupMinutes,BigDecimal runMinutes){}
}
