package com.mom.manufacturing.persistence.inventory;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Transactional inventory reservation adapter for V009.
 *
 * Every operation is tenant-scoped and uses InnoDB row locks plus row_version
 * compare-and-set updates. A host must derive tenantId from its authenticated
 * tenant context, never from an untrusted request body.
 */
public final class JdbcInventoryReservationService {
    private static final RowMapper<Balance> BALANCE_MAPPER = (rs, rowNum) -> new Balance(
            rs.getBigDecimal("on_hand_quantity"),
            rs.getBigDecimal("reserved_quantity"),
            rs.getBigDecimal("safety_stock_quantity"),
            rs.getLong("row_version"));
    private static final RowMapper<Reservation> RESERVATION_MAPPER = (rs, rowNum) -> new Reservation(
            rs.getString("reservation_no"),
            rs.getInt("reservation_line_no"),
            rs.getString("material_code"),
            rs.getString("warehouse_code"),
            rs.getBigDecimal("reserved_quantity"),
            rs.getString("reservation_status"));

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final LongSupplier idSupplier;
    private final Clock clock;

    public JdbcInventoryReservationService(DataSource dataSource, LongSupplier idSupplier, Clock clock) {
        Objects.requireNonNull(dataSource, "dataSource");
        this.jdbc = new JdbcTemplate(dataSource);
        this.transaction = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        this.idSupplier = Objects.requireNonNull(idSupplier, "idSupplier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public InventoryReservationReceipt reserve(InventoryReservationCommand command) {
        Objects.requireNonNull(command, "command");
        return transaction.execute(status -> {
            Balance balance = lockBalance(command.tenantId(), command.materialCode(), command.warehouseCode());
            BigDecimal available = balance.onHand.subtract(balance.reserved).subtract(balance.safetyStock)
                    .max(BigDecimal.ZERO);
            if (available.compareTo(command.quantity()) < 0) {
                throw new InventoryReservationException("Insufficient available inventory for material "
                        + command.materialCode() + " in warehouse " + command.warehouseCode());
            }

            int updated = jdbc.update("""
                    UPDATE mom_inventory_balance
                       SET reserved_quantity = ?, row_version = row_version + 1
                     WHERE tenant_id = ? AND material_code = ? AND warehouse_code = ? AND row_version = ?
                    """,
                    balance.reserved.add(command.quantity()), command.tenantId(), command.materialCode(),
                    command.warehouseCode(), balance.rowVersion);
            if (updated != 1) throw new InventoryReservationException("Inventory balance changed concurrently");

            jdbc.update("""
                    INSERT INTO mom_inventory_reservation
                      (id, tenant_id, reservation_no, reservation_line_no, source_document_type,
                       source_document_no, material_code, warehouse_code, requested_quantity,
                       reserved_quantity, reservation_status, row_version)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'RESERVED', 0)
                    """,
                    nextId(), command.tenantId(), command.reservationNo(), command.reservationLineNo(),
                    command.sourceDocumentType(), command.sourceDocumentNo(), command.materialCode(),
                    command.warehouseCode(), command.quantity(), command.quantity());

            return new InventoryReservationReceipt(command.reservationNo(), command.reservationLineNo(),
                    command.materialCode(), command.warehouseCode(), command.quantity(),
                    InventoryReservationReceipt.Status.RESERVED);
        });
    }

    public InventoryReservationReceipt release(long tenantId, String reservationNo, int lineNo) {
        validateKey(tenantId, reservationNo, lineNo);
        return transaction.execute(status -> {
            Reservation reservation = lockReservation(tenantId, reservationNo, lineNo);
            if ("RELEASED".equals(reservation.status)) return receipt(reservation);
            if (!"RESERVED".equals(reservation.status))
                throw new InventoryReservationException("Only RESERVED inventory can be released");

            Balance balance = lockBalance(tenantId, reservation.materialCode, reservation.warehouseCode);
            if (balance.reserved.compareTo(reservation.quantity) < 0)
                throw new InventoryReservationException("Reserved balance is inconsistent with reservation");

            updateBalance(tenantId, reservation, balance,
                    balance.reserved.subtract(reservation.quantity), balance.onHand);
            updateReservationStatus(tenantId, reservationNo, lineNo, "RELEASED");
            return new InventoryReservationReceipt(reservationNo, lineNo, reservation.materialCode,
                    reservation.warehouseCode, reservation.quantity, InventoryReservationReceipt.Status.RELEASED);
        });
    }

    public InventoryReservationReceipt consume(long tenantId, String reservationNo, int lineNo, Long actorUserId) {
        validateKey(tenantId, reservationNo, lineNo);
        return transaction.execute(status -> {
            Reservation reservation = lockReservation(tenantId, reservationNo, lineNo);
            if ("CONSUMED".equals(reservation.status)) return receipt(reservation);
            if (!"RESERVED".equals(reservation.status))
                throw new InventoryReservationException("Only RESERVED inventory can be consumed");

            Balance balance = lockBalance(tenantId, reservation.materialCode, reservation.warehouseCode);
            if (balance.reserved.compareTo(reservation.quantity) < 0
                    || balance.onHand.compareTo(reservation.quantity) < 0)
                throw new InventoryReservationException("Reserved balance is inconsistent with on-hand inventory");

            updateBalance(tenantId, reservation, balance,
                    balance.reserved.subtract(reservation.quantity), balance.onHand.subtract(reservation.quantity));
            String transactionNo = "ISSUE-" + reservationNo + "-" + lineNo;
            String idempotencyKey = "RESERVATION-CONSUME:" + reservationNo + ":" + lineNo;
            jdbc.update("""
                    INSERT INTO mom_inventory_transaction
                      (id, tenant_id, transaction_no, idempotency_key, material_code, warehouse_code,
                       transaction_type, quantity_delta, source_document_type, source_document_no,
                       occurred_at, actor_user_id, remark)
                    SELECT ?, ?, ?, ?, ?, ?, 'ISSUE', ?, source_document_type, source_document_no,
                           ?, ?, 'Consumed from inventory reservation'
                      FROM mom_inventory_reservation
                     WHERE tenant_id = ? AND reservation_no = ? AND reservation_line_no = ?
                    """,
                    nextId(), tenantId, transactionNo, idempotencyKey, reservation.materialCode,
                    reservation.warehouseCode, reservation.quantity.negate(), Timestamp.from(clock.instant()),
                    actorUserId, tenantId, reservationNo, lineNo);
            updateReservationStatus(tenantId, reservationNo, lineNo, "CONSUMED");
            return new InventoryReservationReceipt(reservationNo, lineNo, reservation.materialCode,
                    reservation.warehouseCode, reservation.quantity, InventoryReservationReceipt.Status.CONSUMED);
        });
    }

    private Balance lockBalance(long tenantId, String material, String warehouse) {
        try {
            return jdbc.queryForObject("""
                    SELECT on_hand_quantity, reserved_quantity, safety_stock_quantity, row_version
                      FROM mom_inventory_balance
                     WHERE tenant_id = ? AND material_code = ? AND warehouse_code = ?
                     FOR UPDATE
                    """, BALANCE_MAPPER, tenantId, material, warehouse);
        } catch (EmptyResultDataAccessException ex) {
            throw new InventoryReservationException("Inventory balance not found for tenant/material/warehouse", ex);
        }
    }

    private Reservation lockReservation(long tenantId, String reservationNo, int lineNo) {
        try {
            return jdbc.queryForObject("""
                    SELECT reservation_no, reservation_line_no, material_code, warehouse_code,
                           reserved_quantity, reservation_status
                      FROM mom_inventory_reservation
                     WHERE tenant_id = ? AND reservation_no = ? AND reservation_line_no = ?
                     FOR UPDATE
                    """, RESERVATION_MAPPER, tenantId, reservationNo, lineNo);
        } catch (EmptyResultDataAccessException ex) {
            throw new InventoryReservationException("Inventory reservation not found in tenant", ex);
        }
    }

    private void updateBalance(long tenantId, Reservation reservation, Balance balance,
                               BigDecimal newReserved, BigDecimal newOnHand) {
        int updated = jdbc.update("""
                UPDATE mom_inventory_balance
                   SET reserved_quantity = ?, on_hand_quantity = ?, row_version = row_version + 1
                 WHERE tenant_id = ? AND material_code = ? AND warehouse_code = ? AND row_version = ?
                """, newReserved, newOnHand, tenantId, reservation.materialCode, reservation.warehouseCode,
                balance.rowVersion);
        if (updated != 1) throw new InventoryReservationException("Inventory balance changed concurrently");
    }

    private void updateReservationStatus(long tenantId, String reservationNo, int lineNo, String newStatus) {
        int updated = jdbc.update("""
                UPDATE mom_inventory_reservation
                   SET reservation_status = ?, row_version = row_version + 1
                 WHERE tenant_id = ? AND reservation_no = ? AND reservation_line_no = ? AND reservation_status = 'RESERVED'
                """, newStatus, tenantId, reservationNo, lineNo);
        if (updated != 1) throw new InventoryReservationException("Inventory reservation changed concurrently");
    }

    private InventoryReservationReceipt receipt(Reservation reservation) {
        InventoryReservationReceipt.Status status = InventoryReservationReceipt.Status.valueOf(reservation.status);
        return new InventoryReservationReceipt(reservation.reservationNo, reservation.lineNo,
                reservation.materialCode, reservation.warehouseCode, reservation.quantity, status);
    }

    private long nextId() {
        long id = idSupplier.getAsLong();
        if (id <= 0) throw new IllegalStateException("ID supplier must return a positive ID");
        return id;
    }

    private static void validateKey(long tenantId, String reservationNo, int lineNo) {
        if (tenantId <= 0) throw new IllegalArgumentException("tenantId must be positive");
        if (reservationNo == null || reservationNo.isBlank() || reservationNo.length() > 79)
            throw new IllegalArgumentException("reservationNo is required and must not exceed 79 characters");
        if (lineNo <= 0) throw new IllegalArgumentException("lineNo must be positive");
    }

    private record Balance(BigDecimal onHand, BigDecimal reserved, BigDecimal safetyStock, long rowVersion) { }
    private record Reservation(String reservationNo, int lineNo, String materialCode, String warehouseCode,
                               BigDecimal quantity, String status) { }
}
