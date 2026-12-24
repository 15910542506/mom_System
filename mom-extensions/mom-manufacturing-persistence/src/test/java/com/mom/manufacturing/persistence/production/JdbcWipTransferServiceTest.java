package com.mom.manufacturing.persistence.production;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class JdbcWipTransferServiceTest {
    private JdbcTemplate jdbc;
    private JdbcWipTransferService service;

    @BeforeEach void setUp() {
        JdbcDataSource ds=new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:wip_"+System.nanoTime()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc=new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE mom_work_order(id BIGINT,tenant_id BIGINT,work_order_no VARCHAR(64),work_order_status VARCHAR(24),deleted TINYINT,PRIMARY KEY(id),UNIQUE(tenant_id,work_order_no))");
        jdbc.execute("CREATE TABLE mom_work_order_operation(id BIGINT,tenant_id BIGINT,work_order_id BIGINT,operation_no INT,planned_quantity DECIMAL(20,6),completed_quantity DECIMAL(20,6),scrapped_quantity DECIMAL(20,6),PRIMARY KEY(id),UNIQUE(tenant_id,work_order_id,operation_no))");
        jdbc.execute("CREATE TABLE mom_work_order_wip_transfer(id BIGINT PRIMARY KEY,tenant_id BIGINT,transfer_no VARCHAR(64),idempotency_key VARCHAR(128),work_order_id BIGINT,from_operation_id BIGINT,to_operation_id BIGINT,transfer_quantity DECIMAL(20,6),transfer_status VARCHAR(16),actor_user_id BIGINT,transferred_at TIMESTAMP,remark VARCHAR(500),UNIQUE(tenant_id,transfer_no),UNIQUE(tenant_id,idempotency_key))");
        jdbc.update("INSERT INTO mom_work_order VALUES(1,77,'WO-1','IN_PROGRESS',0)");
        jdbc.update("INSERT INTO mom_work_order_operation VALUES(10,77,1,10,10,8,0),(20,77,1,20,10,0,0)");
        service=new JdbcWipTransferService(ds,new AtomicLong(100)::incrementAndGet,
            Clock.fixed(Instant.parse("2026-12-24T08:00:00Z"),ZoneOffset.UTC));
    }

    private WipTransferCommand command(String no,String key,String qty) {
        return new WipTransferCommand(77,no,key,"WO-1",10,20,new BigDecimal(qty),9001,"test");
    }

    @Test void transfersOnlyUntransferredGoodQuantityAndIsIdempotent() {
        var first=service.post(command("WIP-1","WIP-KEY-1","8"));
        assertFalse(first.replayed());
        assertTrue(service.post(command("WIP-1","WIP-KEY-1","8")).replayed());
        assertThrows(IllegalArgumentException.class,()->service.post(command("WIP-2","WIP-KEY-2","0.1")));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_work_order_wip_transfer",Integer.class));
        assertEquals(0,new BigDecimal("8").compareTo(jdbc.queryForObject("SELECT SUM(transfer_quantity) FROM mom_work_order_wip_transfer",BigDecimal.class)));
    }

    @Test void rejectsTransferBeyondTargetCapacityAndIdempotencyPayloadReuse() {
        jdbc.update("UPDATE mom_work_order_operation SET planned_quantity=5 WHERE id=20");
        assertThrows(IllegalArgumentException.class,()->service.post(command("WIP-2","WIP-KEY-2","6")));
        service.post(command("WIP-3","WIP-KEY-3","1"));
        assertThrows(IllegalArgumentException.class,()->service.post(command("WIP-OTHER","WIP-KEY-3","1")));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_work_order_wip_transfer",Integer.class));
    }

    @Test void rejectsCrossTenantWorkOrderAndNonForwardOperation() {
        assertThrows(IllegalArgumentException.class,()->service.post(
            new WipTransferCommand(78,"WIP-X","WIP-X","WO-1",10,20,BigDecimal.ONE,9001,null)));
        assertThrows(IllegalArgumentException.class,()->new WipTransferCommand(77,"WIP-BACK","WIP-BACK",
            "WO-1",20,10,BigDecimal.ONE,9001,null));
    }
}
