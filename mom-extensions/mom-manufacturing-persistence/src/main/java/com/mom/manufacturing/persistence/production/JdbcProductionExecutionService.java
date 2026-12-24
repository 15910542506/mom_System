package com.mom.manufacturing.persistence.production;

import com.mom.manufacturing.persistence.material.MasterPage;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongSupplier;

/** Transactional tenant-scoped production orders, work orders, dispatch and immutable reporting. */
public final class JdbcProductionExecutionService {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final LongSupplier ids;
    private final Clock clock;

    public JdbcProductionExecutionService(DataSource ds,LongSupplier ids,Clock clock) {
        jdbc=new JdbcTemplate(Objects.requireNonNull(ds,"dataSource"));
        tx=new TransactionTemplate(new DataSourceTransactionManager(ds));
        this.ids=Objects.requireNonNull(ids,"idSupplier");
        this.clock=Objects.requireNonNull(clock,"clock");
    }

    public ProductionOrderReceipt createProductionOrder(ProductionOrderCommand c) {
        Objects.requireNonNull(c,"command");
        return tx.execute(status -> {
            SalesLine sales=lockSalesLine(c.tenantId(),c.salesOrderId(),c.salesOrderLineId());
            if(!Set.of("CONFIRMED","RELEASED").contains(sales.orderStatus))
                throw new IllegalStateException("Source sales order must be CONFIRMED or RELEASED");
            if(!c.productMaterialCode().equals(sales.materialCode))
                throw new IllegalArgumentException("Production product must match source sales order line material");
            BigDecimal already=jdbc.queryForObject("""
                SELECT COALESCE(SUM(planned_quantity),0) FROM mom_production_order
                 WHERE tenant_id=? AND source_sales_order_id=? AND source_sales_order_line_id=?
                   AND production_status<>'CANCELLED' AND deleted=0
                """,BigDecimal.class,c.tenantId(),c.salesOrderId(),c.salesOrderLineId());
            if(already.add(c.plannedQuantity()).compareTo(sales.remaining)>0)
                throw new IllegalArgumentException("Production planned quantity exceeds unallocated sales demand");
            assertMaterialEnabled(c.tenantId(),c.productMaterialCode());
            LocalDate productionDate=c.plannedStartDate()==null?c.dueDate():c.plannedStartDate();
            assertEffectiveRevision("mom_bom","bom_status",c.tenantId(),c.bomId(),c.productMaterialCode(),productionDate);
            assertEffectiveRevision("mom_routing","routing_status",c.tenantId(),c.routingId(),c.productMaterialCode(),productionDate);
            long id=nextId();
            jdbc.update("""
                INSERT INTO mom_production_order(id,tenant_id,production_order_no,source_sales_order_id,
                  source_sales_order_line_id,product_material_code,planned_quantity,completed_quantity,
                  scrapped_quantity,production_status,planned_start_date,due_date,bom_id,routing_id,lot_no,
                  priority_no,remark,deleted)
                VALUES (?,?,?,?,?,?,?,0,0,'DRAFT',?,?,?,?,?,?,?,0)
                """,id,c.tenantId(),c.productionOrderNo(),c.salesOrderId(),c.salesOrderLineId(),
                c.productMaterialCode(),c.plannedQuantity(),c.plannedStartDate(),c.dueDate(),c.bomId(),
                c.routingId(),c.lotNo(),c.priorityNo(),c.remark());
            return findProductionOrder(c.tenantId(),c.productionOrderNo());
        });
    }

    public ProductionOrderReceipt releaseProductionOrder(long tenantId,String no,long actorUserId) {
        requireTenant(tenantId);requireText(no,64,"productionOrderNo");
        if(actorUserId<=0)throw new IllegalArgumentException("actorUserId must be positive");
        return tx.execute(status -> {
            ProductionHeader h=lockProduction(tenantId,no);
            if(!"DRAFT".equals(h.status))throw new IllegalStateException("Only DRAFT production orders can be released");
            ReleaseSource source=jdbc.queryForObject("""
                SELECT source_sales_order_id,source_sales_order_line_id,COALESCE(planned_start_date,due_date),bom_id,routing_id
                  FROM mom_production_order WHERE tenant_id=? AND id=? FOR UPDATE
                """,(rs,n)->new ReleaseSource(rs.getLong(1),rs.getLong(2),rs.getDate(3).toLocalDate(),rs.getLong(4),rs.getLong(5)),
                tenantId,h.id);
            SalesLine sales=lockSalesLine(tenantId,source.salesOrderId,source.salesLineId);
            if(!Set.of("CONFIRMED","RELEASED").contains(sales.orderStatus)||!h.productCode.equals(sales.materialCode))
                throw new IllegalStateException("Source sales order is no longer eligible for production release");
            BigDecimal allocated=jdbc.queryForObject("""
                SELECT COALESCE(SUM(planned_quantity),0) FROM mom_production_order
                 WHERE tenant_id=? AND source_sales_order_id=? AND source_sales_order_line_id=?
                   AND production_status<>'CANCELLED' AND deleted=0
                """,BigDecimal.class,tenantId,source.salesOrderId,source.salesLineId);
            if(allocated.compareTo(sales.remaining)>0)
                throw new IllegalStateException("Allocated production quantity now exceeds remaining sales demand");
            assertMaterialEnabled(tenantId,h.productCode);
            assertEffectiveRevision("mom_bom","bom_status",tenantId,source.bomId,h.productCode,source.productionDate);
            assertEffectiveRevision("mom_routing","routing_status",tenantId,source.routingId,h.productCode,source.productionDate);
            Integer operations=jdbc.queryForObject("SELECT COUNT(*) FROM mom_routing_operation WHERE tenant_id=? AND routing_id=?",
                    Integer.class,tenantId,h.routingId);
            if(operations==null||operations==0)throw new IllegalStateException("Released routing must contain operations");
            jdbc.update("""
                UPDATE mom_production_order SET production_status='RELEASED',released_by=?,released_at=?
                 WHERE tenant_id=? AND id=? AND production_status='DRAFT' AND deleted=0
                """,actorUserId,Timestamp.from(clock.instant()),tenantId,h.id);
            return findProductionOrder(tenantId,no);
        });
    }

    public ProductionOrderReceipt findProductionOrder(long tenantId,String no) {
        requireTenant(tenantId);requireText(no,64,"productionOrderNo");
        try{return jdbc.queryForObject("""
            SELECT id,tenant_id,production_order_no,source_sales_order_id,source_sales_order_line_id,
              product_material_code,planned_quantity,completed_quantity,scrapped_quantity,production_status,
              planned_start_date,due_date,bom_id,routing_id,lot_no,priority_no,remark
             FROM mom_production_order WHERE tenant_id=? AND production_order_no=? AND deleted=0
            """,(rs,n)->new ProductionOrderReceipt(rs.getLong("id"),rs.getLong("tenant_id"),rs.getString("production_order_no"),
              rs.getLong("source_sales_order_id"),rs.getLong("source_sales_order_line_id"),rs.getString("product_material_code"),
              rs.getBigDecimal("planned_quantity"),rs.getBigDecimal("completed_quantity"),rs.getBigDecimal("scrapped_quantity"),
              rs.getString("production_status"),rs.getDate("planned_start_date")==null?null:rs.getDate("planned_start_date").toLocalDate(),
              rs.getDate("due_date").toLocalDate(),rs.getLong("bom_id"),rs.getLong("routing_id"),rs.getString("lot_no"),
              rs.getInt("priority_no"),rs.getString("remark")),tenantId,no);}
        catch(EmptyResultDataAccessException ex){return null;}
    }

    public MasterPage<ProductionOrderReceipt> searchProductionOrders(long tenantId,String keyword,String status,int pageNum,int pageSize) {
        requireTenant(tenantId);
        if(keyword!=null&&keyword.length()>128)throw new IllegalArgumentException("keyword exceeds 128 characters");
        if(status!=null&&!status.isBlank()&&!Set.of("DRAFT","RELEASED","IN_PROGRESS","COMPLETED","CANCELLED").contains(status))
            throw new IllegalArgumentException("Unsupported production order status");
        if(pageNum<1||pageSize<1||pageSize>200)throw new IllegalArgumentException("Invalid page range");
        StringBuilder where=new StringBuilder(" WHERE tenant_id=? AND deleted=0");
        List<Object> args=new ArrayList<>();args.add(tenantId);
        if(keyword!=null&&!keyword.isBlank()){String p="%"+keyword.replace("!","!!").replace("%","!%").replace("_","!_")+"%";where.append(" AND (production_order_no LIKE ? ESCAPE '!' OR product_material_code LIKE ? ESCAPE '!')");args.add(p);args.add(p);}
        if(status!=null&&!status.isBlank()){where.append(" AND production_status=?");args.add(status);}
        Long total=jdbc.queryForObject("SELECT COUNT(*) FROM mom_production_order"+where,Long.class,args.toArray());
        List<Object> page=new ArrayList<>(args);page.add(pageSize);page.add((long)(pageNum-1)*pageSize);
        List<String> nos=jdbc.query("SELECT production_order_no FROM mom_production_order"+where+" ORDER BY due_date,priority_no,production_order_no,id LIMIT ? OFFSET ?",(rs,n)->rs.getString(1),page.toArray());
        return new MasterPage<>(nos.stream().map(no->findProductionOrder(tenantId,no)).toList(),total==null?0:total,pageNum,pageSize);
    }

    public WorkOrderReceipt createWorkOrder(long tenantId,String productionOrderNo,String workOrderNo,
            BigDecimal quantity,String lotNo,String assignedTeamCode,String remark) {
        requireTenant(tenantId);requireText(productionOrderNo,64,"productionOrderNo");requireText(workOrderNo,64,"workOrderNo");
        if(quantity==null||quantity.signum()<=0||quantity.scale()>6||quantity.precision()>20)throw new IllegalArgumentException("quantity must be positive and fit DECIMAL(20,6)");
        if(lotNo!=null&&lotNo.length()>64)throw new IllegalArgumentException("lotNo exceeds 64 characters");
        if(assignedTeamCode!=null&&assignedTeamCode.length()>64)throw new IllegalArgumentException("assignedTeamCode exceeds 64 characters");
        if(remark!=null&&remark.length()>500)throw new IllegalArgumentException("remark exceeds 500 characters");
        return tx.execute(status -> {
            ProductionHeader p=lockProduction(tenantId,productionOrderNo);
            if(!Set.of("RELEASED","IN_PROGRESS").contains(p.status))throw new IllegalStateException("Production order must be RELEASED or IN_PROGRESS");
            BigDecimal allocated=jdbc.queryForObject("""
                SELECT COALESCE(SUM(planned_quantity),0) FROM mom_work_order
                 WHERE tenant_id=? AND production_order_id=? AND work_order_status<>'CANCELLED' AND deleted=0
                """,BigDecimal.class,tenantId,p.id);
            if(allocated.add(quantity).compareTo(p.planned)>0)throw new IllegalArgumentException("Work order quantity exceeds remaining production quantity");
            long id=nextId();
            jdbc.update("""
                INSERT INTO mom_work_order(id,tenant_id,work_order_no,production_order_id,product_material_code,
                  planned_quantity,completed_quantity,scrapped_quantity,work_order_status,lot_no,assigned_team_code,remark,deleted)
                VALUES (?,?,?,?,?,?,0,0,'CREATED',?,?,?,0)
                """,id,tenantId,workOrderNo,p.id,p.productCode,quantity,lotNo,assignedTeamCode,remark);
            List<RoutingOperationSnapshot> routingOperations=jdbc.query("""
                SELECT id,operation_no,operation_code,operation_name,work_center_code,standard_setup_minutes,standard_run_minutes
                  FROM mom_routing_operation WHERE tenant_id=? AND routing_id=? ORDER BY operation_no
                """,(rs,n)->new RoutingOperationSnapshot(rs.getLong("id"),rs.getInt("operation_no"),
                    rs.getString("operation_code"),rs.getString("operation_name"),rs.getString("work_center_code"),
                    rs.getBigDecimal("standard_setup_minutes"),rs.getBigDecimal("standard_run_minutes")),tenantId,p.routingId);
            for(RoutingOperationSnapshot op:routingOperations) {
                jdbc.update("""
                    INSERT INTO mom_work_order_operation(id,tenant_id,work_order_id,routing_operation_id,
                      operation_no,operation_code,operation_name,work_center_code,standard_setup_minutes,
                      standard_run_minutes,planned_quantity,completed_quantity,scrapped_quantity,operation_status)
                    VALUES (?,?,?,?,?,?,?,?,?,?,?,0,0,'PENDING')
                    """,nextId(),tenantId,id,op.id,op.operationNo,op.operationCode,op.operationName,op.workCenterCode,
                    op.setupMinutes,op.runMinutes,quantity);
            }
            Integer count=jdbc.queryForObject("SELECT COUNT(*) FROM mom_work_order_operation WHERE tenant_id=? AND work_order_id=?",Integer.class,tenantId,id);
            if(count==null||count==0)throw new IllegalStateException("Routing snapshot contains no operations");
            return findWorkOrder(tenantId,workOrderNo);
        });
    }

    public WorkOrderReceipt releaseWorkOrder(long tenantId,String no) {
        requireTenant(tenantId);requireText(no,64,"workOrderNo");
        return tx.execute(status -> {
            WorkHeader h=lockWork(tenantId,no);
            if(!"CREATED".equals(h.status))throw new IllegalStateException("Only CREATED work orders can be released");
            jdbc.update("UPDATE mom_work_order SET work_order_status='RELEASED' WHERE tenant_id=? AND id=? AND work_order_status='CREATED'",
                    tenantId,h.id);
            return findWorkOrder(tenantId,no);
        });
    }

    public MasterPage<WorkOrderReceipt> searchWorkOrders(long tenantId,String keyword,String status,String productionOrderNo,int pageNum,int pageSize) {
        requireTenant(tenantId);
        if(keyword!=null&&keyword.length()>128)throw new IllegalArgumentException("keyword exceeds 128 characters");
        if(status!=null&&!status.isBlank()&&!Set.of("CREATED","RELEASED","IN_PROGRESS","ON_HOLD","COMPLETED","CANCELLED").contains(status))
            throw new IllegalArgumentException("Unsupported work order status");
        if(productionOrderNo!=null&&!productionOrderNo.isBlank())requireText(productionOrderNo,64,"productionOrderNo");
        if(pageNum<1||pageSize<1||pageSize>200)throw new IllegalArgumentException("Invalid page range");
        StringBuilder where=new StringBuilder(" WHERE w.tenant_id=? AND w.deleted=0");
        List<Object> args=new ArrayList<>();args.add(tenantId);
        if(keyword!=null&&!keyword.isBlank()) {
            String pattern="%"+keyword.replace("!","!!").replace("%","!%").replace("_","!_")+"%";
            where.append(" AND (w.work_order_no LIKE ? ESCAPE '!' OR w.product_material_code LIKE ? ESCAPE '!')");
            args.add(pattern);args.add(pattern);
        }
        if(status!=null&&!status.isBlank()){where.append(" AND w.work_order_status=?");args.add(status);}
        if(productionOrderNo!=null&&!productionOrderNo.isBlank()){where.append(" AND p.production_order_no=?");args.add(productionOrderNo);}
        String from=" FROM mom_work_order w JOIN mom_production_order p ON p.tenant_id=w.tenant_id AND p.id=w.production_order_id";
        Long total=jdbc.queryForObject("SELECT COUNT(*)"+from+where,Long.class,args.toArray());
        List<Object> page=new ArrayList<>(args);page.add(pageSize);page.add((long)(pageNum-1)*pageSize);
        List<String> nos=jdbc.query("SELECT w.work_order_no"+from+where+
            " ORDER BY w.id DESC LIMIT ? OFFSET ?",
            (rs,n)->rs.getString(1),page.toArray());
        return new MasterPage<>(nos.stream().map(no->findWorkOrder(tenantId,no)).toList(),total==null?0:total,pageNum,pageSize);
    }

    public WorkOrderReceipt findWorkOrder(long tenantId,String no) {
        requireTenant(tenantId);requireText(no,64,"workOrderNo");
        try{return jdbc.queryForObject("""
            SELECT w.id,w.tenant_id,w.work_order_no,w.production_order_id,w.product_material_code,w.planned_quantity,
              w.completed_quantity,w.scrapped_quantity,w.work_order_status,w.lot_no,w.assigned_team_code,
              (SELECT COUNT(*) FROM mom_work_order_operation o WHERE o.tenant_id=w.tenant_id AND o.work_order_id=w.id) operation_count
             FROM mom_work_order w WHERE w.tenant_id=? AND w.work_order_no=? AND w.deleted=0
            """,(rs,n)->new WorkOrderReceipt(rs.getLong("id"),rs.getLong("tenant_id"),rs.getString("work_order_no"),
              rs.getLong("production_order_id"),rs.getString("product_material_code"),rs.getBigDecimal("planned_quantity"),
              rs.getBigDecimal("completed_quantity"),rs.getBigDecimal("scrapped_quantity"),rs.getString("work_order_status"),
              rs.getString("lot_no"),rs.getString("assigned_team_code"),rs.getInt("operation_count")),tenantId,no);}
        catch(EmptyResultDataAccessException ex){return null;}
    }

    public void dispatchOperation(long tenantId,String workOrderNo,int operationNo,long actorUserId) {
        requireTenant(tenantId);requireText(workOrderNo,64,"workOrderNo");
        if(operationNo<=0)throw new IllegalArgumentException("operationNo must be positive");
        if(actorUserId<=0)throw new IllegalArgumentException("actorUserId must be positive");
        tx.executeWithoutResult(status -> {
            WorkHeader pre=readWork(tenantId,workOrderNo);
            lockProductionById(tenantId,pre.productionId);
            WorkHeader w=lockWork(tenantId,workOrderNo);
            if(!Set.of("RELEASED","IN_PROGRESS").contains(w.status))throw new IllegalStateException("Work order must be RELEASED or IN_PROGRESS");
            OperationHeader op=lockOperation(tenantId,w.id,operationNo);
            Integer pending=jdbc.queryForObject("""
                SELECT COUNT(*) FROM mom_work_order_operation
                 WHERE tenant_id=? AND work_order_id=? AND operation_no<? AND operation_status NOT IN ('COMPLETED','SKIPPED')
                """,Integer.class,tenantId,w.id,operationNo);
            if(pending!=null&&pending>0)throw new IllegalStateException("Previous operations must be completed before dispatch");
            if(!"PENDING".equals(op.status))throw new IllegalStateException("Only PENDING operations can be dispatched");
            jdbc.update("UPDATE mom_work_order_operation SET operation_status='DISPATCHED',started_at=COALESCE(started_at,?) WHERE tenant_id=? AND id=? AND operation_status='PENDING'",
                    Timestamp.from(clock.instant()),tenantId,op.id);
            jdbc.update("UPDATE mom_work_order SET work_order_status='IN_PROGRESS',started_at=COALESCE(started_at,?) WHERE tenant_id=? AND id=?",
                    Timestamp.from(clock.instant()),tenantId,w.id);
            jdbc.update("UPDATE mom_production_order SET production_status='IN_PROGRESS',started_at=COALESCE(started_at,?) WHERE tenant_id=? AND id=? AND production_status='RELEASED'",
                    Timestamp.from(clock.instant()),tenantId,w.productionId);
            insertTraceEvent(tenantId,"OPERATION_DISPATCHED",w.id,op.id,null,actorUserId,
                    Timestamp.from(clock.instant()),"Operation "+operationNo+" dispatched");
        });
    }

    public WorkReportReceipt report(WorkReportCommand c) {
        Objects.requireNonNull(c,"command");
        return tx.execute(status -> {
            WorkHeader pre=readWork(c.tenantId(),c.workOrderNo());
            ProductionHeader production=lockProductionById(c.tenantId(),pre.productionId);
            WorkReportReceipt replay=findReportByKey(c.tenantId(),c.idempotencyKey());
            if(replay!=null) {
                if(!replay.reportNo().equals(c.reportNo())||!replay.workOrderNo().equals(c.workOrderNo())||
                   replay.operationNo()!=c.operationNo()||replay.goodQuantity().compareTo(c.goodQuantity())!=0||
                   replay.scrapQuantity().compareTo(c.scrapQuantity())!=0||!matchesReport(c))
                    throw new IllegalArgumentException("Idempotency key was already used for a different work report");
                return new WorkReportReceipt(replay.id(),replay.tenantId(),replay.reportNo(),replay.workOrderNo(),
                    replay.operationNo(),replay.goodQuantity(),replay.scrapQuantity(),replay.idempotencyKey(),replay.reportedAt(),true);
            }
            WorkHeader w=lockWork(c.tenantId(),c.workOrderNo());
            OperationHeader op=lockOperation(c.tenantId(),w.id,c.operationNo());
            if(!Set.of("RELEASED","IN_PROGRESS").contains(w.status))throw new IllegalStateException("Work order is not released");
            if(!Set.of("DISPATCHED","IN_PROGRESS").contains(op.status))throw new IllegalStateException("Operation must be dispatched before reporting");
            BigDecimal delta=c.goodQuantity().add(c.scrapQuantity());
            if(op.completed.add(op.scrapped).add(delta).compareTo(op.planned)>0)
                throw new IllegalArgumentException("Work report exceeds operation planned quantity");
            Integer firstOperation=jdbc.queryForObject(
                "SELECT MIN(operation_no) FROM mom_work_order_operation WHERE tenant_id=? AND work_order_id=?",
                Integer.class,c.tenantId(),w.id);
            if(firstOperation!=null && c.operationNo()>firstOperation) {
                BigDecimal receivedWip=jdbc.queryForObject("""
                    SELECT COALESCE(SUM(transfer_quantity),0) FROM mom_work_order_wip_transfer
                     WHERE tenant_id=? AND work_order_id=? AND to_operation_id=? AND transfer_status='POSTED'
                    """,BigDecimal.class,c.tenantId(),w.id,op.id);
                BigDecimal remainingWip=(receivedWip==null?BigDecimal.ZERO:receivedWip)
                    .subtract(op.completed).subtract(op.scrapped);
                if(delta.compareTo(remainingWip)>0)
                    throw new IllegalArgumentException("Work report exceeds WIP received from prior operation");
            }
            Integer maxOp=jdbc.queryForObject("SELECT MAX(operation_no) FROM mom_work_order_operation WHERE tenant_id=? AND work_order_id=?",
                    Integer.class,c.tenantId(),w.id);
            boolean finalOperation=maxOp!=null&&maxOp==c.operationNo();
            if(finalOperation&&w.completed.add(w.scrapped).add(delta).compareTo(w.planned)>0)
                throw new IllegalArgumentException("Final operation report exceeds work order planned quantity");
            if(finalOperation&&production.completed.add(production.scrapped).add(delta).compareTo(production.planned)>0)
                throw new IllegalArgumentException("Final operation report exceeds production order planned quantity");
            long id=nextId();
            jdbc.update("""
                INSERT INTO mom_work_report(id,tenant_id,report_no,work_order_id,work_order_operation_id,
                  good_quantity,scrap_quantity,operator_user_id,shift_code,reported_at,idempotency_key,remark)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?)
                """,id,c.tenantId(),c.reportNo(),w.id,op.id,c.goodQuantity(),c.scrapQuantity(),
                c.operatorUserId(),c.shiftCode(),Timestamp.valueOf(c.reportedAt()),c.idempotencyKey(),c.remark());
            insertTraceEvent(c.tenantId(),"WORK_REPORTED",w.id,op.id,id,c.operatorUserId(),
                    Timestamp.valueOf(c.reportedAt()),"Report "+c.reportNo()+" posted: good="+c.goodQuantity()+", scrap="+c.scrapQuantity());
            BigDecimal opGood=op.completed.add(c.goodQuantity()),opScrap=op.scrapped.add(c.scrapQuantity());
            boolean opDone=opGood.add(opScrap).compareTo(op.planned)==0;
            jdbc.update("""
                UPDATE mom_work_order_operation SET completed_quantity=?,scrapped_quantity=?,
                  operation_status=?,completed_at=CASE WHEN ? THEN ? ELSE completed_at END
                 WHERE tenant_id=? AND id=?
                """,opGood,opScrap,opDone?"COMPLETED":"IN_PROGRESS",opDone,Timestamp.valueOf(c.reportedAt()),c.tenantId(),op.id);
            if(finalOperation) {
                BigDecimal woGood=w.completed.add(c.goodQuantity()),woScrap=w.scrapped.add(c.scrapQuantity());
                boolean woDone=woGood.add(woScrap).compareTo(w.planned)==0;
                jdbc.update("""
                    UPDATE mom_work_order SET completed_quantity=?,scrapped_quantity=?,work_order_status=?,
                      completed_at=CASE WHEN ? THEN ? ELSE completed_at END
                     WHERE tenant_id=? AND id=?
                    """,woGood,woScrap,woDone?"COMPLETED":"IN_PROGRESS",woDone,Timestamp.valueOf(c.reportedAt()),c.tenantId(),w.id);
                BigDecimal poGood=production.completed.add(c.goodQuantity()),poScrap=production.scrapped.add(c.scrapQuantity());
                boolean poDone=poGood.add(poScrap).compareTo(production.planned)==0;
                jdbc.update("""
                    UPDATE mom_production_order SET completed_quantity=?,scrapped_quantity=?,production_status=?,
                      completed_at=CASE WHEN ? THEN ? ELSE completed_at END
                     WHERE tenant_id=? AND id=?
                    """,poGood,poScrap,poDone?"COMPLETED":"IN_PROGRESS",poDone,Timestamp.valueOf(c.reportedAt()),c.tenantId(),production.id);
            }
            return new WorkReportReceipt(id,c.tenantId(),c.reportNo(),c.workOrderNo(),c.operationNo(),
                    c.goodQuantity(),c.scrapQuantity(),c.idempotencyKey(),c.reportedAt(),false);
        });
    }

    public List<ProductionTraceEventReceipt> findProductionTrace(long tenantId,String workOrderNo,int limit) {
        requireTenant(tenantId);
        requireText(workOrderNo,64,"workOrderNo");
        if(limit<1||limit>200)throw new IllegalArgumentException("limit must be between 1 and 200");
        WorkHeader work=readWork(tenantId,workOrderNo);
        return jdbc.query("""
            SELECT e.event_no,e.event_type,w.work_order_no,o.operation_no,r.report_no,
                   e.actor_user_id,e.event_at,e.event_summary
              FROM mom_production_trace_event e
              JOIN mom_work_order w ON w.tenant_id=e.tenant_id AND w.id=e.work_order_id
              JOIN mom_work_order_operation o ON o.tenant_id=e.tenant_id AND o.id=e.work_order_operation_id
              LEFT JOIN mom_work_report r ON r.tenant_id=e.tenant_id AND r.id=e.work_report_id
             WHERE e.tenant_id=? AND e.work_order_id=?
             ORDER BY e.event_at DESC,e.id DESC LIMIT ?
            """,(rs,n)->new ProductionTraceEventReceipt(rs.getString("event_no"),rs.getString("event_type"),
                rs.getString("work_order_no"),rs.getInt("operation_no"),rs.getString("report_no"),
                rs.getLong("actor_user_id"),rs.getTimestamp("event_at").toLocalDateTime(),
                rs.getString("event_summary")),tenantId,work.id,limit);
    }

    private void insertTraceEvent(long tenantId,String type,long workOrderId,long operationId,Long reportId,
            long actorUserId,Timestamp eventAt,String summary) {
        long id=nextId();
        jdbc.update("""
            INSERT INTO mom_production_trace_event(id,tenant_id,event_no,event_type,work_order_id,
              work_order_operation_id,work_report_id,actor_user_id,event_at,event_summary)
            VALUES (?,?,?,?,?,?,?,?,?,?)
            """,id,tenantId,"TRC-"+id,type,workOrderId,operationId,reportId,actorUserId,eventAt,summary);
    }

    /** Returns the immutable shop-floor report history for one tenant-owned work order. */
    public List<WorkReportReceipt> findWorkReports(long tenantId,String workOrderNo,Integer operationNo,int limit) {
        requireTenant(tenantId);
        requireText(workOrderNo,64,"workOrderNo");
        if(operationNo!=null&&operationNo<=0)throw new IllegalArgumentException("operationNo must be positive");
        if(limit<1||limit>200)throw new IllegalArgumentException("limit must be between 1 and 200");
        WorkHeader work=readWork(tenantId,workOrderNo);
        String sql="""
            SELECT r.id,r.tenant_id,r.report_no,w.work_order_no,o.operation_no,r.good_quantity,
                   r.scrap_quantity,r.idempotency_key,r.reported_at
              FROM mom_work_report r
              JOIN mom_work_order w ON w.tenant_id=r.tenant_id AND w.id=r.work_order_id
              JOIN mom_work_order_operation o ON o.tenant_id=r.tenant_id AND o.id=r.work_order_operation_id
             WHERE r.tenant_id=? AND r.work_order_id=?
            """+(operationNo==null?"":" AND o.operation_no=?")+" ORDER BY r.reported_at DESC,r.id DESC LIMIT ?";
        List<Object> args=new ArrayList<>(List.of(tenantId,work.id));
        if(operationNo!=null)args.add(operationNo);
        args.add(limit);
        return jdbc.query(sql,(rs,n)->new WorkReportReceipt(rs.getLong("id"),rs.getLong("tenant_id"),
            rs.getString("report_no"),rs.getString("work_order_no"),rs.getInt("operation_no"),
            rs.getBigDecimal("good_quantity"),rs.getBigDecimal("scrap_quantity"),rs.getString("idempotency_key"),
            rs.getTimestamp("reported_at").toLocalDateTime(),false),args.toArray());
    }

    /** Calculates progress from the persisted operation snapshots and posted reports. */
    public WorkOrderProgressReceipt findWorkOrderProgress(long tenantId,String workOrderNo) {
        requireTenant(tenantId);
        WorkOrderReceipt work=findWorkOrder(tenantId,workOrderNo);
        if(work==null)throw new IllegalArgumentException("Work order does not exist in authenticated tenant");
        List<WorkOrderProgressReceipt.OperationProgress> operations=jdbc.query("""
            SELECT o.operation_no,o.operation_code,o.operation_name,o.operation_status,
                   o.planned_quantity,o.completed_quantity,o.scrapped_quantity,
                   (SELECT COUNT(*) FROM mom_work_report r
                     WHERE r.tenant_id=o.tenant_id AND r.work_order_operation_id=o.id) report_count,
                   o.id operation_id
              FROM mom_work_order_operation o
             WHERE o.tenant_id=? AND o.work_order_id=?
             ORDER BY o.operation_no
            """,(rs,n)->new WorkOrderProgressReceipt.OperationProgress(
                rs.getInt("operation_no"),rs.getString("operation_code"),rs.getString("operation_name"),
                rs.getString("operation_status"),rs.getBigDecimal("planned_quantity"),
                rs.getBigDecimal("completed_quantity"),rs.getBigDecimal("scrapped_quantity"),
                rs.getLong("report_count"),rs.getLong("operation_id")),tenantId,work.id());
        return new WorkOrderProgressReceipt(work.workOrderNo(),work.workOrderStatus(),work.plannedQuantity(),
            work.completedQuantity(),work.scrappedQuantity(),operations);
    }

    private boolean matchesReport(WorkReportCommand c) {
        Integer count=jdbc.queryForObject("""
            SELECT COUNT(*) FROM mom_work_report r
              JOIN mom_work_order w ON w.tenant_id=r.tenant_id AND w.id=r.work_order_id
             WHERE r.tenant_id=? AND r.idempotency_key=? AND r.operator_user_id=? AND r.shift_code=?
               AND r.reported_at=? AND COALESCE(r.remark,'')=COALESCE(?,'')
               AND w.work_order_no=?
            """,Integer.class,c.tenantId(),c.idempotencyKey(),c.operatorUserId(),c.shiftCode(),
            Timestamp.valueOf(c.reportedAt()),c.remark(),c.workOrderNo());
        return count!=null&&count==1;
    }
    private WorkReportReceipt findReportByKey(long tenant,String key) {
        List<WorkReportReceipt> rows=jdbc.query("""
            SELECT r.id,r.tenant_id,r.report_no,w.work_order_no,o.operation_no,r.good_quantity,r.scrap_quantity,
              r.idempotency_key,r.reported_at FROM mom_work_report r
              JOIN mom_work_order w ON w.tenant_id=r.tenant_id AND w.id=r.work_order_id
              JOIN mom_work_order_operation o ON o.tenant_id=r.tenant_id AND o.id=r.work_order_operation_id
             WHERE r.tenant_id=? AND r.idempotency_key=? FOR UPDATE
            """,(rs,n)->new WorkReportReceipt(rs.getLong("id"),rs.getLong("tenant_id"),rs.getString("report_no"),
                rs.getString("work_order_no"),rs.getInt("operation_no"),rs.getBigDecimal("good_quantity"),
                rs.getBigDecimal("scrap_quantity"),rs.getString("idempotency_key"),rs.getTimestamp("reported_at").toLocalDateTime(),false),tenant,key);
        return rows.isEmpty()?null:rows.get(0);
    }
    private SalesLine lockSalesLine(long tenant,long orderId,long lineId) {
        try{return jdbc.queryForObject("""
            SELECT so.order_status,sol.material_code,sol.ordered_quantity,sol.shipped_quantity
             FROM mom_sales_order_line sol JOIN mom_sales_order so ON so.tenant_id=sol.tenant_id AND so.id=sol.sales_order_id
             WHERE sol.tenant_id=? AND sol.sales_order_id=? AND sol.id=? AND so.deleted=0 FOR UPDATE
            """,(rs,n)->new SalesLine(rs.getString(1),rs.getString(2),rs.getBigDecimal(3).subtract(rs.getBigDecimal(4))),tenant,orderId,lineId);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Sales order line does not exist in authenticated tenant");}
    }
    private void assertMaterialEnabled(long tenant,String code) {
        Integer n=jdbc.queryForObject("SELECT COUNT(*) FROM mom_material WHERE tenant_id=? AND material_code=? AND material_status='ENABLED' AND deleted=0",Integer.class,tenant,code);
        if(n==null||n!=1)throw new IllegalArgumentException("Production material is missing or disabled in authenticated tenant");
    }
    private void assertEffectiveRevision(String table,String statusColumn,long tenant,long id,String product,LocalDate date) {
        String sql="SELECT COUNT(*) FROM "+table+" WHERE tenant_id=? AND id=? AND "+statusColumn+"='RELEASED' AND parent_material_code=? AND effective_from<=? AND (effective_to IS NULL OR effective_to>=?) AND deleted=0";
        Integer n=jdbc.queryForObject(sql,Integer.class,tenant,id,product,date,date);
        if(n==null||n!=1)throw new IllegalArgumentException("BOM/routing revision must be released and effective for the production product/date");
    }
    private ProductionHeader lockProduction(long tenant,String no) {
        try{return jdbc.queryForObject("""
            SELECT id,product_material_code,planned_quantity,completed_quantity,scrapped_quantity,production_status,routing_id
             FROM mom_production_order WHERE tenant_id=? AND production_order_no=? AND deleted=0 FOR UPDATE
            """,(rs,n)->new ProductionHeader(rs.getLong(1),rs.getString(2),rs.getBigDecimal(3),rs.getBigDecimal(4),
                rs.getBigDecimal(5),rs.getString(6),rs.getLong(7)),tenant,no);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Production order does not exist in authenticated tenant");}
    }
    private ProductionHeader lockProductionById(long tenant,long id) {
        try{return jdbc.queryForObject("""
            SELECT id,product_material_code,planned_quantity,completed_quantity,scrapped_quantity,production_status,routing_id
             FROM mom_production_order WHERE tenant_id=? AND id=? AND deleted=0 FOR UPDATE
            """,(rs,n)->new ProductionHeader(rs.getLong(1),rs.getString(2),rs.getBigDecimal(3),rs.getBigDecimal(4),
                rs.getBigDecimal(5),rs.getString(6),rs.getLong(7)),tenant,id);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Production order does not exist in authenticated tenant");}
    }
    private WorkHeader readWork(long tenant,String no) {
        try{return jdbc.queryForObject("SELECT id,production_order_id,work_order_status,planned_quantity,completed_quantity,scrapped_quantity FROM mom_work_order WHERE tenant_id=? AND work_order_no=? AND deleted=0",
            (rs,n)->new WorkHeader(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getBigDecimal(4),rs.getBigDecimal(5),rs.getBigDecimal(6)),tenant,no);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Work order does not exist in authenticated tenant");}
    }
    private WorkHeader lockWork(long tenant,String no) {
        try{return jdbc.queryForObject("SELECT id,production_order_id,work_order_status,planned_quantity,completed_quantity,scrapped_quantity FROM mom_work_order WHERE tenant_id=? AND work_order_no=? AND deleted=0 FOR UPDATE",
            (rs,n)->new WorkHeader(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getBigDecimal(4),rs.getBigDecimal(5),rs.getBigDecimal(6)),tenant,no);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Work order does not exist in authenticated tenant");}
    }
    private OperationHeader lockOperation(long tenant,long workId,int no) {
        try{return jdbc.queryForObject("""
            SELECT id,planned_quantity,completed_quantity,scrapped_quantity,operation_status FROM mom_work_order_operation
             WHERE tenant_id=? AND work_order_id=? AND operation_no=? FOR UPDATE
            """,(rs,n)->new OperationHeader(rs.getLong(1),rs.getBigDecimal(2),rs.getBigDecimal(3),rs.getBigDecimal(4),rs.getString(5)),tenant,workId,no);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Work order operation does not exist in authenticated tenant");}
    }
    private long nextId(){long id=ids.getAsLong();if(id<=0)throw new IllegalStateException("ID supplier must return positive ID");return id;}
    private static void requireTenant(long id){if(id<=0)throw new IllegalArgumentException("tenantId must be positive");}
    private static void requireText(String v,int max,String f){if(v==null||v.isBlank()||v.length()>max)throw new IllegalArgumentException(f+" is required and must not exceed "+max+" characters");}
    private record RoutingOperationSnapshot(long id,int operationNo,String operationCode,String operationName,String workCenterCode,BigDecimal setupMinutes,BigDecimal runMinutes){}
    private record ReleaseSource(long salesOrderId,long salesLineId,LocalDate productionDate,long bomId,long routingId){}
    private record SalesLine(String orderStatus,String materialCode,BigDecimal remaining){}
    private record ProductionHeader(long id,String productCode,BigDecimal planned,BigDecimal completed,BigDecimal scrapped,String status,long routingId){}
    private record WorkHeader(long id,long productionId,String status,BigDecimal planned,BigDecimal completed,BigDecimal scrapped){}
    private record OperationHeader(long id,BigDecimal planned,BigDecimal completed,BigDecimal scrapped,String status){}
}
