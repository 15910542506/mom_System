package com.mom.manufacturing.persistence.inventory;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.Objects;
import java.util.function.LongSupplier;

/** Atomic tenant-scoped stock movements with a durable idempotency ledger. */
public final class JdbcInventoryMovementService {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final LongSupplier idSupplier;
    private final Clock clock;

    public JdbcInventoryMovementService(DataSource dataSource, LongSupplier idSupplier, Clock clock) {
        Objects.requireNonNull(dataSource, "dataSource");
        jdbc = new JdbcTemplate(dataSource);
        transaction = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        this.idSupplier = Objects.requireNonNull(idSupplier, "idSupplier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public InventoryMovementReceipt post(InventoryMovementCommand command) {
        Objects.requireNonNull(command, "command");
        try {
            return transaction.execute(status -> {
            lockIdempotencyKey(command);
            InventoryMovementReceipt prior = findByIdempotency(command);
            if (prior != null) return replay(command, prior);

            // The unique location key serializes first-time balance creation on MySQL/InnoDB.
            jdbc.update("""
                    INSERT INTO mom_inventory_balance
                      (id, tenant_id, material_code, warehouse_code, on_hand_quantity,
                       reserved_quantity, safety_stock_quantity, row_version)
                    VALUES (?, ?, ?, ?, 0, 0, 0, 0)
                    ON DUPLICATE KEY UPDATE id = id
                    """, nextId(), command.tenantId(), command.materialCode(), command.warehouseCode());

            Balance balance = lockBalance(command);
            prior = findByIdempotency(command);
            if (prior != null) return replay(command, prior);

            BigDecimal newOnHand = balance.onHand.add(command.quantityDelta());
            if (newOnHand.signum() < 0 || newOnHand.compareTo(balance.reserved) < 0)
                throw new InventoryReservationException("Movement would make on-hand stock lower than reserved stock");
            if (command.lotNo() != null) {
                jdbc.update("""
                    INSERT INTO mom_inventory_lot_balance
                      (id,tenant_id,material_code,warehouse_code,lot_no,on_hand_quantity,row_version)
                    VALUES (?,?,?,?,?,0,0) ON DUPLICATE KEY UPDATE id=id
                    """, nextId(), command.tenantId(), command.materialCode(), command.warehouseCode(), command.lotNo());
                LotBalance lot = jdbc.queryForObject("""
                    SELECT on_hand_quantity,row_version FROM mom_inventory_lot_balance
                     WHERE tenant_id=? AND material_code=? AND warehouse_code=? AND lot_no=? FOR UPDATE
                    """,(rs,n)->new LotBalance(rs.getBigDecimal(1),rs.getLong(2)),
                    command.tenantId(),command.materialCode(),command.warehouseCode(),command.lotNo());
                BigDecimal newLot = lot.onHand.add(command.quantityDelta());
                if (newLot.signum() < 0) throw new InventoryReservationException("Movement exceeds available quantity in lot " + command.lotNo());
                jdbc.update("""
                    UPDATE mom_inventory_lot_balance SET on_hand_quantity=?,row_version=row_version+1
                     WHERE tenant_id=? AND material_code=? AND warehouse_code=? AND lot_no=? AND row_version=?
                    """,newLot,command.tenantId(),command.materialCode(),command.warehouseCode(),command.lotNo(),lot.rowVersion);
            }
            if (command.type() == InventoryMovementCommand.Type.ISSUE) {
                BigDecimal available = balance.onHand.subtract(balance.reserved).subtract(balance.safetyStock)
                        .max(BigDecimal.ZERO);
                if (command.quantityDelta().abs().compareTo(available) > 0)
                    throw new InventoryReservationException("Issue exceeds available stock after reservations and safety stock");
            }

            int updated = jdbc.update("""
                    UPDATE mom_inventory_balance
                       SET on_hand_quantity = ?, row_version = row_version + 1
                     WHERE tenant_id = ? AND material_code = ? AND warehouse_code = ? AND row_version = ?
                    """, newOnHand, command.tenantId(), command.materialCode(), command.warehouseCode(), balance.rowVersion);
            if (updated != 1) throw new InventoryReservationException("Inventory balance changed concurrently");

            jdbc.update("""
                    INSERT INTO mom_inventory_transaction
                      (id, tenant_id, transaction_no, idempotency_key, material_code, warehouse_code,lot_no,
                       transaction_type, quantity_delta, source_document_type, source_document_no,
                       occurred_at, actor_user_id, remark)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, nextId(), command.tenantId(), command.transactionNo(), command.idempotencyKey(),
                    command.materialCode(), command.warehouseCode(),command.lotNo(), command.type().name(), command.quantityDelta(),
                    command.sourceDocumentType(), command.sourceDocumentNo(), Timestamp.from(clock.instant()),
                    command.actorUserId(), command.remark());

            return new InventoryMovementReceipt(command.transactionNo(), command.idempotencyKey(),
                    command.materialCode(), command.warehouseCode(), command.type(), command.quantityDelta(),
                    newOnHand, balance.reserved, balance.rowVersion + 1, false);
            });
        } catch (DuplicateKeyException collision) {
            InventoryMovementReceipt prior = findByIdempotency(command);
            if (prior == null) throw collision;
            return replay(command, prior);
        }
    }

    private void lockIdempotencyKey(InventoryMovementCommand command) {
        jdbc.update("""
                INSERT INTO mom_inventory_idempotency_lock (id, tenant_id, idempotency_key)
                VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE id = id
                """, nextId(), command.tenantId(), command.idempotencyKey());
        // INSERT .. ON DUPLICATE KEY UPDATE acquires and retains the unique-row lock
        // until this transaction commits; no follow-up read is required.
    }

    private InventoryMovementReceipt replay(InventoryMovementCommand command, InventoryMovementReceipt prior) {
        verifySameRequest(command, prior);
        return new InventoryMovementReceipt(prior.transactionNo(), prior.idempotencyKey(),
                prior.materialCode(), prior.warehouseCode(), prior.type(), prior.quantityDelta(),
                prior.onHandQuantity(), prior.reservedQuantity(), prior.rowVersion(), true);
    }

    private InventoryMovementReceipt findByIdempotency(InventoryMovementCommand command) {
        try {
            return jdbc.queryForObject("""
                    SELECT t.transaction_no, t.idempotency_key, t.material_code, t.warehouse_code,
                           t.transaction_type, t.quantity_delta, b.on_hand_quantity, b.reserved_quantity,
                           b.row_version
                      FROM mom_inventory_transaction t
                      JOIN mom_inventory_balance b
                        ON b.tenant_id=t.tenant_id AND b.material_code=t.material_code AND b.warehouse_code=t.warehouse_code
                     WHERE t.tenant_id=? AND t.idempotency_key=?
                     FOR UPDATE
                    """, (rs, rowNum) -> new InventoryMovementReceipt(rs.getString("transaction_no"),
                    rs.getString("idempotency_key"), rs.getString("material_code"), rs.getString("warehouse_code"),
                    InventoryMovementCommand.Type.valueOf(rs.getString("transaction_type")),
                    rs.getBigDecimal("quantity_delta"), rs.getBigDecimal("on_hand_quantity"),
                    rs.getBigDecimal("reserved_quantity"), rs.getLong("row_version"), false),
                    command.tenantId(), command.idempotencyKey());
        } catch (EmptyResultDataAccessException ex) {
            return null;
        }
    }

    private void verifySameRequest(InventoryMovementCommand command, InventoryMovementReceipt prior) {
        String priorLot = jdbc.queryForObject("SELECT lot_no FROM mom_inventory_transaction WHERE tenant_id=? AND idempotency_key=?",
                String.class, command.tenantId(), command.idempotencyKey());
        if (!Objects.equals(priorLot, command.lotNo())
                || !prior.transactionNo().equals(command.transactionNo())
                || !prior.materialCode().equals(command.materialCode())
                || !prior.warehouseCode().equals(command.warehouseCode())
                || prior.type() != command.type()
                || prior.quantityDelta().compareTo(command.quantityDelta()) != 0)
            throw new InventoryReservationException("Idempotency key was already used for a different movement");
    }

    private Balance lockBalance(InventoryMovementCommand command) {
        return jdbc.queryForObject("""
                SELECT on_hand_quantity, reserved_quantity, safety_stock_quantity, row_version
                  FROM mom_inventory_balance
                 WHERE tenant_id=? AND material_code=? AND warehouse_code=?
                 FOR UPDATE
                """, (rs, rowNum) -> new Balance(rs.getBigDecimal("on_hand_quantity"),
                rs.getBigDecimal("reserved_quantity"), rs.getBigDecimal("safety_stock_quantity"),
                rs.getLong("row_version")), command.tenantId(), command.materialCode(), command.warehouseCode());
    }

    private long nextId() {
        long id = idSupplier.getAsLong();
        if (id <= 0) throw new IllegalStateException("ID supplier must return a positive ID");
        return id;
    }

    private record Balance(BigDecimal onHand, BigDecimal reserved, BigDecimal safetyStock, long rowVersion) { }
    private record LotBalance(BigDecimal onHand,long rowVersion) { }
}
