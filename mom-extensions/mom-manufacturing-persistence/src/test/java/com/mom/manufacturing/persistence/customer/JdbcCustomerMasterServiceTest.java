package com.mom.manufacturing.persistence.customer;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

class JdbcCustomerMasterServiceTest {
    private JdbcTemplate jdbc;
    private JdbcCustomerMasterService service;

    @BeforeEach void setUp() {
        JdbcDataSource ds=new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:customer;MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc=new JdbcTemplate(ds);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_customer(
                  id BIGINT NOT NULL,tenant_id BIGINT NOT NULL,customer_code VARCHAR(64) NOT NULL,
                  customer_name VARCHAR(160) NOT NULL,customer_status VARCHAR(20) NOT NULL,region VARCHAR(64),
                  credit_days INT NOT NULL,contact_name VARCHAR(80),contact_phone VARCHAR(40),email VARCHAR(160),
                  address VARCHAR(500),remark VARCHAR(500),deleted TINYINT DEFAULT 0,
                  PRIMARY KEY(id),UNIQUE(tenant_id,customer_code))
                """);
        jdbc.update("DELETE FROM mom_customer");
        jdbc.update("""
                INSERT INTO mom_customer(id,tenant_id,customer_code,customer_name,customer_status,region,credit_days,deleted)
                VALUES (1,77,'CUS-001','阳光母婴连锁','ENABLED','华东',30,0),
                       (2,77,'CUS-002','优童用品贸易','ENABLED','华南',45,0),
                       (3,78,'CUS-001','其他租户客户','ENABLED','华北',0,0),
                       (4,77,'CUS-OLD','已删除客户','DISABLED','华东',0,1)
                """);
        service=new JdbcCustomerMasterService(ds,()->100L);
    }

    @Test void createsUpdatesAndDisablesCustomerWithinTenant() {
        var created=service.create(77,"CUS-003","新客户","华中",15,"李经理","13800000003","sales@example.test","武汉","测试");
        assertEquals("ENABLED",created.customerStatus());
        var updated=service.update(77,"CUS-003","新客户（修订）","华东",30,"王经理","13800000004","new@example.test","上海","更新");
        assertEquals("新客户（修订）",updated.customerName());
        assertEquals(30,updated.creditDays());
        assertEquals("DISABLED",service.setStatus(77,"CUS-003","DISABLED").customerStatus());
        assertThrows(IllegalArgumentException.class,()->service.update(78,"CUS-003","跨租户",null,0,null,null,null,null,null));
    }

    @Test void searchesByTenantStatusAndStablePagination() {
        var first=service.search(77,"CUS-","ENABLED",1,1);
        var second=service.search(77,"CUS-","ENABLED",2,1);
        assertEquals(2,first.total());
        assertEquals(2,second.total());
        assertNotEquals(first.records().get(0).customerCode(),second.records().get(0).customerCode());
        assertEquals(1,service.search(78,"CUS-001",null,1,20).total());
        assertEquals(0,service.search(79,null,null,1,20).total());
    }

    @Test void excludesDeletedAndValidatesFieldsAndPagination() {
        assertNull(service.findByCode(77,"CUS-OLD"));
        assertNull(service.findByCode(79,"CUS-001"));
        assertThrows(IllegalArgumentException.class,()->service.create(77,"CUS-BAD","客户",null,-1,null,null,null,null,null));
        assertThrows(IllegalArgumentException.class,()->service.create(77,"CUS-BAD","客户",null,0,null,null,"bad-email",null,null));
        assertThrows(IllegalArgumentException.class,()->service.search(77,null,"UNKNOWN",1,20));
        assertThrows(IllegalArgumentException.class,()->service.search(77,null,null,1,201));
        assertEquals(0,service.search(77,"%_",null,1,20).total());
    }
}
