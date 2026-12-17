package org.apollo.data.gateway.infrastructure.framework.sms;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import javax.sql.DataSource;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.StringValue;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apollo.data.gateway.application.service.system.SmsConfigService;
import org.apollo.data.gateway.application.service.system.TenantSmsConfigService;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigSaveDTO;
import org.apollo.data.gateway.domain.service.system.SmsConfigServiceImpl;
import org.apollo.data.gateway.domain.service.system.TenantSmsConfigServiceImpl;
import org.apollo.data.gateway.infrastructure.mapper.SmsConfigMapper;
import org.apollo.data.gateway.infrastructure.mapper.SmsTemplateMapper;
import org.apollo.data.gateway.infrastructure.mapper.TenantInfoMapper;
import org.apollo.data.gateway.infrastructure.mapper.TenantSmsConfigMapper;
import org.apollo.data.gateway.infrastructure.repository.system.SmsConfigRepositoryImpl;
import org.apollo.data.gateway.infrastructure.repository.system.SmsTemplateRepositoryImpl;
import org.apollo.data.gateway.infrastructure.repository.system.TenantInfoRepositoryImpl;
import org.apollo.data.gateway.infrastructure.repository.system.TenantSmsConfigRepositoryImpl;
import org.apollo.data.gateway.interfaces.controller.system.SmsConfigController;
import org.apollo.data.gateway.interfaces.controller.system.SmsTemplateController;
import org.apollo.data.gateway.interfaces.controller.system.TenantSmsConfigController;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 进程内 H2 MySQL 模式，使用生产 Mapper、Repository、Service 和 Spring 事务代理。 不加载应用启动配置，也不连接本地或远程业务数据库。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
@SpringJUnitConfig(SmsManagementPersistenceIntegrationTest.TestConfig.class)
class SmsManagementPersistenceIntegrationTest {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private TenantSmsConfigService mounts;

    @Autowired
    private SmsConfigService configs;

    @Autowired
    private org.apollo.data.gateway.application.service.system.SmsTemplateService templates;

    private JdbcTemplate jdbc;

    @BeforeEach
    void prepareSchema() throws Exception {
        com.github.sparkzxl.core.context.RequestLocalContextHolder.setTenantId("context-tenant");
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("DROP ALL OBJECTS");
        // Reuse production SMS DDL. Only remove MySQL engine options and non-unique index
        // syntax.
        String sql = Files.readString(Path.of("../sql/gateway-full-idempotent-mysql-ddl.sql"));
        var ddl = Pattern.compile(
                "(?s)CREATE TABLE IF NOT EXISTS (sys_sms_config|sys_sms_template|sys_tenant_sms_config) \\(.*?\\) ENGINE[^;]*;")
            .matcher(sql);
        int tables = 0;
        while (ddl.find()) {
            String statement = ddl.group()
                .replaceAll("(?s) ENGINE[^;]*;", ";")
                .replaceAll("(?m)^    KEY idx_[^\\n]+\\n", "")
                .replaceAll(",\\s*\\)", ")")
                .replaceAll("UNIQUE KEY \\w+", "UNIQUE");
            jdbc.execute(statement);
            tables++;
        }
        assertThat(tables).isEqualTo(3);
        jdbc.execute("""
                CREATE TABLE tenant_info(id bigint PRIMARY KEY, tenant_id varchar(64) UNIQUE,
                name varchar(128), address varchar(255), access_url varchar(255), contact varchar(64),
                email varchar(128), phone_number varchar(32), expiration_date_time timestamp,
                status boolean, created_at timestamp, updated_at timestamp)
                """);
        jdbc.update(
                "INSERT INTO tenant_info(id, tenant_id, status) VALUES (1, 'tenant-a', true), (2, 'tenant-b', true)");
        for (long id = 1; id <= 3; id++) {
            jdbc.update(
                    """
                            INSERT INTO sys_sms_config(id,config_code,config_name,provider,sign_name,access_key_id,
                            access_key_secret,endpoint,status,config_version)
                            VALUES (?, ?, 'test-config', 'ALIYUN', 'test-sign', 'test-key', 'test-only-secret', 'sms.aliyuncs.com', 1, 1)
                            """,
                    id, "config-" + id);
        }
        jdbc.update(
                "INSERT INTO sys_tenant_sms_config(id,tenant_id,sms_config_id,is_default,status) VALUES (10,'tenant-a',1,1,1)");
    }

    @Test
    void explicitTenantQueriesAndWritesIgnoreUnrelatedCurrentTenant() {
        // Tenant interceptor always supplies 'context-tenant'; class-level mapper ignore
        // must win.
        mounts.save(mount("tenant-b", 2));
        var list = mounts.list(new TenantSmsConfigDTO().setTenantId("tenant-b"));
        assertThat(list).hasSize(1);
        assertThat(list.getFirst().getTenantId()).isEqualTo("tenant-b");
        assertThat(mounts.list(new TenantSmsConfigDTO())).hasSize(2);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sys_tenant_sms_config WHERE tenant_id='context-tenant'",
                Integer.class))
            .isZero();
    }

    @Test
    void rollbackRestoresPreviousDefaultAfterNewMountFails() {
        var transaction = new TransactionTemplate(transactionManager);
        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            mounts.save(mount("tenant-a", 2));
            throw new IllegalStateException("simulated failure after default switch");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(defaultCount("tenant-a")).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "SELECT sms_config_id FROM sys_tenant_sms_config WHERE tenant_id='tenant-a' AND is_default=1",
                Long.class))
            .isEqualTo(1);
        assertThat(
                jdbc.queryForObject("SELECT COUNT(*) FROM sys_tenant_sms_config WHERE sms_config_id=2", Integer.class))
            .isZero();
    }

    @Test
    void concurrentDefaultMountsLeaveExactlyOneDefault() throws Exception {
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> saveAfterBarrier(2, ready, start));
            var second = executor.submit(() -> saveAfterBarrier(3, ready, start));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);
        }
        finally {
            start.countDown();
        }
        assertThat(defaultCount("tenant-a")).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sys_tenant_sms_config WHERE tenant_id='tenant-a'",
                Integer.class))
            .isEqualTo(3);
    }

    @Test
    void blankSecretUpdatePreservesStoredValueAndIncrementsVersion() {
        var request = new SmsConfigUpdateDTO().setId(1L)
            .setConfigCode("config-1")
            .setConfigName("renamed")
            .setProvider("TENCENT")
            .setSignName("test-sign")
            .setAccessKeyId("test-key")
            .setAccessKeySecret(" ")
            .setSdkAppId("1400000000")
            .setRegion("ap-guangzhou")
            .setStatus(true);
        assertThat(configs.updateById(request)).isTrue();
        assertThat(jdbc.queryForObject("SELECT access_key_secret FROM sys_sms_config WHERE id=1", String.class))
            .isEqualTo("test-only-secret");
        assertThat(jdbc.queryForObject("SELECT config_version FROM sys_sms_config WHERE id=1", Long.class))
            .isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT endpoint FROM sys_sms_config WHERE id=1", String.class)).isNull();
        assertThat(configs.getById(1L).getAccessKeySecretMasked()).isEqualTo("******");
    }

    @Test
    void mountedConfigurationCannotBeDeleted() {
        assertThatThrownBy(() -> configs.deleteById(1L)).isInstanceOf(RuntimeException.class);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sys_sms_config WHERE id=1", Integer.class)).isEqualTo(1);
    }

    @org.junit.jupiter.api.AfterEach
    void clearRequestContext() {
        com.github.sparkzxl.core.context.RequestLocalContextHolder.remove();
    }

    @Test
    void controllerRoundTripPreservesExplicitTenantFilteringAndSecretMasking() throws Exception {
        var mvc = mvc();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
            .post("/admin/tenant-sms-config/save")
            .contentType("application/json")
            .content("{\"tenantId\":\"tenant-b\",\"smsConfigId\":2,\"isDefault\":true,\"status\":true}"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
            .post("/admin/tenant-sms-config/page")
            .param("current", "1")
            .param("size", "10")
            .contentType("application/json")
            .content("{\"tenantId\":\"tenant-b\"}"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.total").value(1))
            .andExpect(
                    org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.records[0].tenantId")
                        .value("tenant-b"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/admin/sms-config/getById")
            .param("id", "1"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.accessKeySecret")
                .doesNotExist())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                .jsonPath("$.accessKeySecretMasked")
                .value("******"))
            .andExpect(
                    org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.accessKeyConfigured")
                        .value(true));
    }

    @Test
    void controllerRejectsMissingTenantAndServesBusinessEnumOptions() throws Exception {
        var mvc = mvc();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
            .post("/admin/tenant-sms-config/save")
            .contentType("application/json")
            .content("{\"smsConfigId\":2,\"isDefault\":true,\"status\":true}"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
            .get("/admin/sms-template/business-codes"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].value")
                .value("REGISTER"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].id")
                .doesNotExist());
    }

    private org.springframework.test.web.servlet.MockMvc mvc() {
        // Deliberately scoped to MVC serialization/validation and real service
        // persistence, not application auth.
        return org.springframework.test.web.servlet.setup.MockMvcBuilders
            .standaloneSetup(new SmsConfigController(configs),
                    new SmsTemplateController(templates),
                    new TenantSmsConfigController(mounts))
            .build();
    }

    private void saveAfterBarrier(long configId, CountDownLatch ready, CountDownLatch start) {
        ready.countDown();
        try {
            if (!start.await(5, TimeUnit.SECONDS))
                throw new IllegalStateException("barrier timed out");
            mounts.save(mount("tenant-a", configId));
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private TenantSmsConfigSaveDTO mount(String tenantId, long configId) {
        return new TenantSmsConfigSaveDTO().setTenantId(tenantId)
            .setSmsConfigId(configId)
            .setIsDefault(true)
            .setStatus(true);
    }

    private int defaultCount(String tenantId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM sys_tenant_sms_config WHERE tenant_id=? AND is_default=1",
                Integer.class, tenantId);
    }

    /**
     * Test兼容旧版平台的应用、租户及 SM4 参数配置。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     */
    @Configuration
    @EnableTransactionManagement
    @Import({ SmsConfigRepositoryImpl.class, SmsTemplateRepositoryImpl.class, TenantSmsConfigRepositoryImpl.class,
            TenantInfoRepositoryImpl.class, SmsConfigServiceImpl.class, TenantSmsConfigServiceImpl.class,
            org.apollo.data.gateway.domain.service.system.SmsTemplateServiceImpl.class })
    static class TestConfig {

        @Bean
        DataSource dataSource() {
            var source = new JdbcDataSource();
            source.setURL("jdbc:h2:mem:sms-management;MODE=MySQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000");
            return source;
        }

        @Bean
        PlatformTransactionManager transactionManager(DataSource source) {
            return new DataSourceTransactionManager(source);
        }

        @Bean
        SqlSessionFactory sqlSessionFactory(DataSource source) throws Exception {
            var configuration = new MybatisConfiguration();
            configuration.setMapUnderscoreToCamelCase(true);
            configuration.addMapper(SmsConfigMapper.class);
            configuration.addMapper(SmsTemplateMapper.class);
            configuration.addMapper(TenantSmsConfigMapper.class);
            configuration.addMapper(TenantInfoMapper.class);
            var interceptor = new MybatisPlusInterceptor();
            interceptor.addInnerInterceptor(new TenantLineInnerInterceptor(new TenantLineHandler() {
                /**
                 * {@inheritDoc}
                 */
                @Override
                public Expression getTenantId() {
                    return new StringValue("context-tenant");
                }

                /**
                 * {@inheritDoc}
                 */
                @Override
                public boolean ignoreTable(String name) {
                    return !"sys_tenant_sms_config".equalsIgnoreCase(name);
                }
            }));
            interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.H2));
            var factory = new MybatisSqlSessionFactoryBean();
            factory.setDataSource(source);
            factory.setConfiguration(configuration);
            var globalConfig = new com.baomidou.mybatisplus.core.config.GlobalConfig();
            globalConfig.setMetaObjectHandler(
                    new org.apollo.data.gateway.infrastructure.framework.config.AutoMetaDataHandler());
            factory.setGlobalConfig(globalConfig);
            factory.setPlugins(interceptor);
            return factory.getObject();
        }

        @Bean
        SqlSessionTemplate sqlSessionTemplate(SqlSessionFactory factory) {
            return new SqlSessionTemplate(factory);
        }

        @Bean
        SmsConfigMapper smsConfigMapper(SqlSessionTemplate session) {
            return session.getMapper(SmsConfigMapper.class);
        }

        @Bean
        SmsTemplateMapper smsTemplateMapper(SqlSessionTemplate session) {
            return session.getMapper(SmsTemplateMapper.class);
        }

        @Bean
        TenantSmsConfigMapper tenantSmsConfigMapper(SqlSessionTemplate session) {
            return session.getMapper(TenantSmsConfigMapper.class);
        }

        @Bean
        TenantInfoMapper tenantInfoMapper(SqlSessionTemplate session) {
            return session.getMapper(TenantInfoMapper.class);
        }

    }

}
