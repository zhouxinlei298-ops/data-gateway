package org.apollo.data.gateway.infrastructure.framework.config.create;

import cn.hutool.core.io.resource.ResourceUtil;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-07-09 17:31:30
 */
@Slf4j
@Component
public class ShardingTableInitializer implements InitializingBean {

    private final DataSource dataSource;

    public ShardingTableInitializer(CreateDataSourceProperties dataSourceProperties) {
        // 3. 创建数据源并执行
        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setJdbcUrl(dataSourceProperties.getUrl());
        hikariConfig.setUsername(dataSourceProperties.getUsername());
        hikariConfig.setPassword(dataSourceProperties.getPassword());
        hikariConfig.setDriverClassName(dataSourceProperties.getDriverClassName());
        hikariConfig.setMaximumPoolSize(10);
        hikariConfig.setConnectionTimeout(30000);
        hikariConfig.setIdleTimeout(600000);
        this.dataSource = new HikariDataSource(hikariConfig);
    }


    private void testConnection() throws Exception {
        try (Connection conn = dataSource.getConnection()) {
            log.info("数据库连接测试成功: {}", conn.getMetaData().getURL());
        } catch (SQLException e) {
            log.error("数据库连接失败", e);
            throw e;
        }
    }


    @Override
    public void afterPropertiesSet() throws Exception {
        log.info("开始初始化分片表...");
        testConnection();
        createTemplateTable();
        createShardingTables(2025, 2027);
        validateTablesCreated(2025, 2027);
        log.info("分片表初始化完成");
    }

    private void createTemplateTable() throws Exception {
        String sql = ResourceUtil.readUtf8Str("db/migration/sys_transform_task_instance_template.sql");
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    private void createShardingTables(int startYear, int endYear) throws Exception {
        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("MM");
        log.info("开始创建分片表，年份范围: {} - {}", startYear, endYear);

        for (int year = startYear; year <= endYear; year++) {
            for (int month = 1; month <= 12; month++) {
                String monthStr = monthFormatter.format(LocalDate.of(year, month, 1));
                String table1 = "sys_transform_task_instance_" + year + monthStr + "1";
                String table2 = "sys_transform_task_instance_" + year + monthStr + "2";

                try (Connection conn = dataSource.getConnection();
                     Statement stmt = conn.createStatement()) {

                    if (!tableExists(table1)) {
                        stmt.execute("CREATE TABLE `" + table1 + "` LIKE `sys_transform_task_instance_template`");
                        log.debug("创建表: {}", table1);
                    } else {
                        log.debug("表已存在: {}", table1);
                    }

                    if (!tableExists(table2)) {
                        stmt.execute("CREATE TABLE `" + table2 + "` LIKE `sys_transform_task_instance_template`");
                        log.debug("创建表: {}", table2);
                    } else {
                        log.debug("表已存在: {}", table2);
                    }
                } catch (SQLException e) {
                    log.error("创建分片表失败: {}", table1, e);
                    throw e;
                }
            }
        }

        int totalTables = (endYear - startYear + 1) * 24;
        log.info("分片表创建完成，共创建 {} 张表", totalTables);
    }

    private void validateTablesCreated(int startYear, int endYear) throws Exception {
        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("MM");
        log.info("开始验证分片表存在性...");
        int missingCount = 0;

        for (int year = startYear; year <= endYear; year++) {
            for (int month = 1; month <= 12; month++) {
                String monthStr = monthFormatter.format(LocalDate.of(year, month, 1));
                String table1 = "sys_transform_task_instance_" + year + monthStr + "1";
                String table2 = "sys_transform_task_instance_" + year + monthStr + "2";

                if (!tableExists(table1)) {
                    log.error("验证失败：表 {} 不存在", table1);
                    missingCount++;
                }

                if (!tableExists(table2)) {
                    log.error("验证失败：表 {} 不存在", table2);
                    missingCount++;
                }
            }
        }

        if (missingCount > 0) {
            throw new IllegalStateException("分片表验证失败，缺少 " + missingCount + " 张表");
        }

        log.info("所有分片表验证通过");
    }

    private boolean tableExists(String tableName) throws Exception {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            String sql = "SELECT COUNT(*) FROM information_schema.tables " +
                    "WHERE table_schema = DATABASE() " +
                    "AND table_name = '" + tableName + "'";

            try (ResultSet rs = stmt.executeQuery(sql)) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }
}
