package com.mom.manufacturing.persistence.supplier;

import com.mom.manufacturing.persistence.material.MasterPage;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

class JdbcSupplierMasterServiceTest {
    private JdbcSupplierMasterService service;

    @BeforeEach void setUp() {
        JdbcDataSource ds=new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:supplier;MODE=MySQL;DB_CLOSE_DELAY=-1");
        JdbcTemplate jdbc=new JdbcTemplate(ds);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_supplier (
                  id BIGINT NOT NULL,tenant_id BIGINT NOT NULL,supplier_code VARCHAR(64) NOT NULL,
                  supplier_name VARCHAR(160) NOT NULL,supplier_status VARCHAR(20) NOT NULL,
                  contact_name VARCHAR(80),contact_phone VARCHAR(40),email VARCHAR(160),address VARCHAR(500),
                  payment_terms_days INT NOT NULL,currency_code CHAR(3) NOT NULL,remark VARCHAR(500),
                  deleted TINYINT NOT NULL DEFAULT 0,PRIMARY KEY(id),UNIQUE(tenant_id,supplier_code))
                """);
        jdbc.update("DELETE FROM mom_supplier");
        jdbc.update("""
                INSERT INTO mom_supplier(id,tenant_id,supplier_code,supplier_name,supplier_status,contact_name,
                  contact_phone,email,address,payment_terms_days,currency_code,remark,deleted)
                VALUES (1,77,'SUP-001','华东铝材供应商','ENABLED','王经理','13800001001','sales@example.com','浙江杭州',30,'CNY','铝材主供',0),
                       (2,77,'SUP-002','安全织物供应商','ENABLED','陈经理',NULL,NULL,'江苏苏州',45,'CNY',NULL,0),
                       (3,78,'SUP-001','其他租户供应商','ENABLED',NULL,NULL,NULL,NULL,0,'CNY',NULL,0),
                       (4,77,'SUP-OLD','已删除供应商','DISABLED',NULL,NULL,NULL,NULL,0,'CNY',NULL,1)
                """);
        service=new JdbcSupplierMasterService(ds,()->100L);
    }

    @Test void createsUpdatesAndDisablesSupplierWithinTenant() {
        SupplierReceipt created=service.create(77,"SUP-003","童车轮组供应商","刘经理","13800001003","sales@example.org","广东东莞",30,"CNY","轮组及刹车总成");
        assertEquals("ENABLED",created.supplierStatus());
        SupplierReceipt updated=service.update(77,"SUP-003","童车轮组供应商（修订）","刘经理","13800001004","new@example.org","广东东莞",45,"CNY","更新付款条件");
        assertEquals("童车轮组供应商（修订）",updated.supplierName());
        assertEquals(45,updated.paymentTermsDays());
        assertEquals("DISABLED",service.setStatus(77,"SUP-003","DISABLED").supplierStatus());
        assertThrows(IllegalArgumentException.class,()->service.update(78,"SUP-003","跨租户",null,null,null,null,0,"CNY",null));
    }

    @Test void searchesWithTenantFiltersAndStablePagination() {
        MasterPage<SupplierReceipt> first=service.search(77,"供应商","ENABLED",1,1);
        assertEquals(2,first.total());
        MasterPage<SupplierReceipt> second=service.search(77,"供应商","ENABLED",2,1);
        assertEquals(2,second.total());
        assertNotEquals(first.records().get(0).supplierCode(),second.records().get(0).supplierCode());
        assertEquals(1,service.search(78,"其他租户",null,1,20).total());
        assertThrows(IllegalArgumentException.class,()->service.search(77,null,null,0,20));
        assertThrows(IllegalArgumentException.class,()->service.search(77,null,null,1,201));
    }

    @Test void findsSupplierOnlyInTenantAndExcludesDeletedRecords() {
        SupplierReceipt result=service.findByCode(77,"SUP-001");
        assertNotNull(result);
        assertEquals("华东铝材供应商",result.supplierName());
        assertEquals(30,result.paymentTermsDays());
        assertNull(service.findByCode(79,"SUP-001"));
        assertNull(service.findByCode(77,"SUP-OLD"));
    }

    @Test void validatesInputAndEscapesLikeWildcards() {
        assertThrows(IllegalArgumentException.class,()->service.create(77,"BAD","供应商",null,null,"not-an-email",null,0,"CNY",null));
        assertThrows(IllegalArgumentException.class,()->service.create(77,"BAD","供应商",null,null,null,null,-1,"CNY",null));
        assertThrows(IllegalArgumentException.class,()->service.create(77,"BAD","供应商",null,null,null,null,0,"cny",null));
        assertEquals(0,service.search(77,"%_",null,1,20).total());
    }
}
