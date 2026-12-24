package com.mom.platform.security;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

import javax.sql.DataSource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MySqlTenantIsolationIntegrationTest {

    private static DataSource dataSource;
    private static SqlSessionFactory sessionFactory;

    @BeforeAll
    static void prepareDatabase() throws Exception {
        String jdbcUrl = System.getenv("MYSQL_TEST_URL");
        String username = System.getenv("MYSQL_TEST_USER");
        String password = System.getenv("MYSQL_TEST_PASSWORD");
        Assumptions.assumeTrue(
            jdbcUrl != null && !jdbcUrl.isBlank()
                && username != null && !username.isBlank()
                && password != null,
            "Skipping MySQL integration test: set MYSQL_TEST_URL, MYSQL_TEST_USER and MYSQL_TEST_PASSWORD"
        );
        dataSource = new DriverManagerDataSource(jdbcUrl, username, password);
        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement()) {
            statement.execute("""
                CREATE TABLE mom_work_order (
                    id BIGINT NOT NULL PRIMARY KEY,
                    tenant_id BIGINT NOT NULL,
                    code VARCHAR(80) NOT NULL,
                    status VARCHAR(20) NOT NULL
                ) ENGINE=InnoDB
                """);
            statement.execute("""
                CREATE TABLE flow_task (
                    id BIGINT NOT NULL PRIMARY KEY,
                    tenant_id VARCHAR(40) NOT NULL,
                    task_code VARCHAR(80) NOT NULL,
                    status VARCHAR(20) NOT NULL
                ) ENGINE=InnoDB
                """);
        }

        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.setEnvironment(new Environment("mysql-it", new JdbcTransactionFactory(), dataSource));
        configuration.addMapper(TenantIsolationMapper.class);

        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new MomTenantInsertGuardInterceptor());
        interceptor.addInnerInterceptor(new TenantLineInnerInterceptor(new MomTenantLineHandler()));
        configuration.addInterceptor(interceptor);

        sessionFactory = new MybatisSqlSessionFactoryBuilder().build(configuration);
    }

    @BeforeEach
    void clearRows() throws Exception {
        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement()) {
            statement.execute("TRUNCATE TABLE mom_work_order");
            statement.execute("TRUNCATE TABLE flow_task");
        }
    }

    @Test
    void isolatesMomBigintAndWarmFlowVarcharTenantColumnsAcrossCrud() {
        insertTenantRows(101L, "WO-101", "TASK-101");
        insertTenantRows(202L, "WO-202", "TASK-202");

        try (var scope = TenantContext.open(new TenantIdentity(101L, 7L, 0L));
             SqlSession session = sessionFactory.openSession(true)) {
            TenantIsolationMapper mapper = session.getMapper(TenantIsolationMapper.class);
            assertEquals(1, mapper.countWorkOrders());
            assertEquals(1, mapper.countFlowTasks());

            mapper.updateWorkOrder("CLOSED");
            mapper.updateFlowTask("CLOSED");
            assertEquals(1, mapper.countWorkOrdersWithStatus("CLOSED"));
            assertEquals(1, mapper.countFlowTasksWithStatus("CLOSED"));

            mapper.deleteWorkOrder();
            mapper.deleteFlowTask();
            assertEquals(0, mapper.countWorkOrders());
            assertEquals(0, mapper.countFlowTasks());
        }

        try (var scope = TenantContext.open(new TenantIdentity(202L, 8L, 0L));
             SqlSession session = sessionFactory.openSession(true)) {
            TenantIsolationMapper mapper = session.getMapper(TenantIsolationMapper.class);
            assertEquals(1, mapper.countWorkOrders());
            assertEquals(1, mapper.countFlowTasks());
            assertEquals(0, mapper.countWorkOrdersWithStatus("CLOSED"));
            assertEquals(0, mapper.countFlowTasksWithStatus("CLOSED"));
        }
    }

    @Test
    void refusesTenantScopedReadsWhenNoTrustedContextExists() {
        try (SqlSession session = sessionFactory.openSession(true)) {
            TenantIsolationMapper mapper = session.getMapper(TenantIsolationMapper.class);
            PersistenceException exception = org.junit.jupiter.api.Assertions.assertThrows(
                PersistenceException.class, mapper::countWorkOrders);
            Throwable rootCause = exception;
            while (rootCause.getCause() != null) {
                rootCause = rootCause.getCause();
            }
            org.junit.jupiter.api.Assertions.assertInstanceOf(IllegalStateException.class, rootCause);
            org.junit.jupiter.api.Assertions.assertEquals("Tenant context is required", rootCause.getMessage());
        }
    }

    private void insertTenantRows(long tenantId, String workOrderCode, String taskCode) {
        try (var scope = TenantContext.open(new TenantIdentity(tenantId, tenantId, 0L));
             SqlSession session = sessionFactory.openSession(true)) {
            TenantIsolationMapper mapper = session.getMapper(TenantIsolationMapper.class);
            mapper.insertWorkOrder(tenantId, workOrderCode);
            mapper.insertFlowTask(tenantId, taskCode);
        }
    }

    interface TenantIsolationMapper {
        @Insert("INSERT INTO mom_work_order (id, code, status) VALUES (#{id}, #{code}, 'OPEN')")
        int insertWorkOrder(@Param("id") long id, @Param("code") String code);

        @Insert("INSERT INTO flow_task (id, task_code, status) VALUES (#{id}, #{code}, 'OPEN')")
        int insertFlowTask(@Param("id") long id, @Param("code") String code);

        @Select("SELECT COUNT(*) FROM mom_work_order")
        int countWorkOrders();

        @Select("SELECT COUNT(*) FROM flow_task")
        int countFlowTasks();

        @Select("SELECT COUNT(*) FROM mom_work_order WHERE status = #{status}")
        int countWorkOrdersWithStatus(@Param("status") String status);

        @Select("SELECT COUNT(*) FROM flow_task WHERE status = #{status}")
        int countFlowTasksWithStatus(@Param("status") String status);

        @Update("UPDATE mom_work_order SET status = #{status}")
        int updateWorkOrder(@Param("status") String status);

        @Update("UPDATE flow_task SET status = #{status}")
        int updateFlowTask(@Param("status") String status);

        @Delete("DELETE FROM mom_work_order")
        int deleteWorkOrder();

        @Delete("DELETE FROM flow_task")
        int deleteFlowTask();
    }
}
