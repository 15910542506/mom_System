package com.mom.manufacturing.persistence.production;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.Objects;
import java.util.function.LongSupplier;

/** Serialized, idempotent transfer of reported-good WIP between operations of one work order. */
public final class JdbcWipTransferService {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final LongSupplier ids;
    private final Clock clock;

    public JdbcWipTransferService(DataSource ds, LongSupplier ids, Clock clock) {
        jdbc=new JdbcTemplate(Objects.requireNonNull(ds));
        tx=new TransactionTemplate(new DataSourceTransactionManager(ds));
        this.ids=Objects.requireNonNull(ids); this.clock=Objects.requireNonNull(clock);
    }

    public WipTransferReceipt post(WipTransferCommand c) {
        Objects.requireNonNull(c);
        try {
            return tx.execute(status -> {
                Work work=lockWork(c.tenantId(),c.workOrderNo());
                WipTransferReceipt replay=findReplay(c);
                if (replay!=null) return new WipTransferReceipt(replay.transferNo(),replay.quantity(),true);
                if (!"RELEASED".equals(work.status) && !"IN_PROGRESS".equals(work.status))
                    throw new IllegalArgumentException("Work order must be released or in progress");
                Operation from=lockOperation(c.tenantId(),work.id,c.fromOperationNo());
                Operation to=lockOperation(c.tenantId(),work.id,c.toOperationNo());
                Integer immediatePredecessor=jdbc.queryForObject("""
                    SELECT MAX(operation_no) FROM mom_work_order_operation
                     WHERE tenant_id=? AND work_order_id=? AND operation_no<?
                    """,Integer.class,c.tenantId(),work.id,c.toOperationNo());
                if (from.id==to.id || immediatePredecessor==null || immediatePredecessor!=c.fromOperationNo())
                    throw new IllegalArgumentException("WIP must transfer from the immediately preceding operation");
                BigDecimal transferred=quantity(c.tenantId(),work.id,from.id,true);
                BigDecimal available=from.completed.subtract(transferred);
                if (c.quantity().compareTo(available) > 0)
                    throw new IllegalArgumentException("WIP transfer exceeds source operation's untransferred good quantity");
                BigDecimal received=quantity(c.tenantId(),work.id,to.id,false);
                BigDecimal remainingCapacity=to.planned.subtract(received);
                if (c.quantity().compareTo(remainingCapacity) > 0)
                    throw new IllegalArgumentException("WIP transfer exceeds target operation remaining capacity");
                jdbc.update("""
                    INSERT INTO mom_work_order_wip_transfer
                      (id,tenant_id,transfer_no,idempotency_key,work_order_id,from_operation_id,
                       to_operation_id,transfer_quantity,transfer_status,actor_user_id,transferred_at,remark)
                    VALUES(?,?,?,?,?,?,?,?,'POSTED',?,?,?)
                    """,nextId(),c.tenantId(),c.transferNo(),c.idempotencyKey(),work.id,from.id,to.id,
                        c.quantity(),c.actorUserId(),Timestamp.from(clock.instant()),c.remark());
                return new WipTransferReceipt(c.transferNo(),c.quantity(),false);
            });
        } catch (DuplicateKeyException ex) {
            WipTransferReceipt replay=findReplay(c);
            if (replay!=null) return new WipTransferReceipt(replay.transferNo(),replay.quantity(),true);
            throw ex;
        }
    }

    private WipTransferReceipt findReplay(WipTransferCommand c) {
        try {
            return jdbc.queryForObject("""
                SELECT transfer_no,transfer_quantity,work_order_id,from_operation_id,to_operation_id
                  FROM mom_work_order_wip_transfer WHERE tenant_id=? AND idempotency_key=?
                """,(rs,n)->{
                    if (!c.transferNo().equals(rs.getString(1))
                        || c.quantity().compareTo(rs.getBigDecimal(2))!=0
                        || !c.workOrderNo().equals(workOrderNo(c.tenantId(),rs.getLong(3)))
                        || !matchesOperation(c.tenantId(),rs.getLong(4),c.fromOperationNo())
                        || !matchesOperation(c.tenantId(),rs.getLong(5),c.toOperationNo()))
                        throw new IllegalArgumentException("WIP idempotency key was reused with different payload");
                    return new WipTransferReceipt(rs.getString(1),rs.getBigDecimal(2),true);
                },c.tenantId(),c.idempotencyKey());
        } catch (EmptyResultDataAccessException ex) { return null; }
    }
    private String workOrderNo(long tenant,long workId) {
        return jdbc.queryForObject("SELECT work_order_no FROM mom_work_order WHERE tenant_id=? AND id=?",String.class,tenant,workId);
    }
    private boolean matchesOperation(long tenant,long operationId,int operationNo) {
        Integer n=jdbc.queryForObject("SELECT operation_no FROM mom_work_order_operation WHERE tenant_id=? AND id=?",Integer.class,tenant,operationId);
        return n!=null && n==operationNo;
    }
    private BigDecimal quantity(long tenant,long work,long operation,boolean outbound) {
        String col=outbound?"from_operation_id":"to_operation_id";
        BigDecimal n=jdbc.queryForObject("SELECT COALESCE(SUM(transfer_quantity),0) FROM mom_work_order_wip_transfer WHERE tenant_id=? AND work_order_id=? AND "+col+"=? AND transfer_status='POSTED'",BigDecimal.class,tenant,work,operation);
        return n==null?BigDecimal.ZERO:n;
    }
    private Work lockWork(long tenant,String no) {
        try{return jdbc.queryForObject("""
            SELECT id,work_order_status FROM mom_work_order
             WHERE tenant_id=? AND work_order_no=? AND deleted=0 FOR UPDATE
            """,(rs,n)->new Work(rs.getLong(1),rs.getString(2)),tenant,no);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Work order not found in tenant");}
    }
    private Operation lockOperation(long tenant,long work,int no) {
        try{return jdbc.queryForObject("""
            SELECT id,planned_quantity,completed_quantity,scrapped_quantity
              FROM mom_work_order_operation
             WHERE tenant_id=? AND work_order_id=? AND operation_no=? FOR UPDATE
            """,(rs,n)->new Operation(rs.getLong(1),rs.getBigDecimal(2),rs.getBigDecimal(3),rs.getBigDecimal(4)),tenant,work,no);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Work order operation not found in tenant");}
    }
    private long nextId(){long id=ids.getAsLong();if(id<=0)throw new IllegalStateException("ID supplier must return positive ID");return id;}
    private record Work(long id,String status){}
    private record Operation(long id,BigDecimal planned,BigDecimal completed,BigDecimal scrapped){}
    public record WipTransferReceipt(String transferNo,BigDecimal quantity,boolean replayed){}
}
