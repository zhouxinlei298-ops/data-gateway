package org.apollo.data.gateway.infrastructure.framework.config.create;

import cn.hutool.core.io.resource.ResourceUtil;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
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
        String sql1 = ResourceUtil.readUtf8Str("db/migration/sys_transform_task_instance_template.sql");
        String sql2 = ResourceUtil.readUtf8Str("db/migration/sys_transform_task_log_template.sql");

        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql1);
            stmt.execute(sql2);
        }
    }

    private void createShardingTables(int startYear, int endYear) throws Exception {
        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("MM");
        log.info("开始创建分片表，年份范围: {} - {}", startYear, endYear);

        for (int year = startYear; year <= endYear; year++) {
            for (int month = 1; month <= 12; month++) {
                String monthStr = monthFormatter.format(LocalDate.of(year, month, 1));
                String instanceTable1 = "sys_transform_task_instance_" + year + monthStr + "1";
                String instanceTable2 = "sys_transform_task_instance_" + year + monthStr + "2";
                String logTable1 = "sys_transform_task_log_" + year + monthStr + "1";
                String logTable2 = "sys_transform_task_log_" + year + monthStr + "2";

                try (Connection conn = dataSource.getConnection();
                     Statement stmt = conn.createStatement()) {

                    createTableIfNotExists(stmt, instanceTable1, "sys_transform_task_instance_template");
                    createTableIfNotExists(stmt, instanceTable2, "sys_transform_task_instance_template");
                    createTableIfNotExists(stmt, logTable1, "sys_transform_task_log_template");
                    createTableIfNotExists(stmt, logTable2, "sys_transform_task_log_template");
                } catch (SQLException e) {
                    log.error("创建分片表失败", e);
                    throw e;
                }
            }
        }

        int totalTables = (endYear - startYear + 1) * 48;
        log.info("分片表创建完成，共创建 {} 张表", totalTables);
    }

    private void createTableIfNotExists(Statement stmt, String tableName, String templateTable) throws Exception {
        if (!tableExists(tableName)) {
            stmt.execute("CREATE TABLE `" + tableName + "` LIKE `" + templateTable + "`");
            log.debug("创建表: {}", tableName);
        } else {
            log.debug("表已存在: {}", tableName);
        }
    }

    private void validateTablesCreated(int startYear, int endYear) throws Exception {
        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("MM");
        log.info("开始验证分片表存在性...");
        int missingCount = 0;

        for (int year = startYear; year <= endYear; year++) {
            for (int month = 1; month <= 12; month++) {
                String monthStr = monthFormatter.format(LocalDate.of(year, month, 1));
                String instanceTable1 = "sys_transform_task_instance_" + year + monthStr + "1";
                String instanceTable2 = "sys_transform_task_instance_" + year + monthStr + "2";
                String logTable1 = "sys_transform_task_log_" + year + monthStr + "1";
                String logTable2 = "sys_transform_task_log_" + year + monthStr + "2";
                missingCount += validateTableExists(instanceTable1) ? 0 : 1;
                missingCount += validateTableExists(instanceTable2) ? 0 : 1;
                missingCount += validateTableExists(logTable1) ? 0 : 1;
                missingCount += validateTableExists(logTable2) ? 0 : 1;
            }
        }

        if (missingCount > 0) {
            throw new IllegalStateException("分片表验证失败，缺少 " + missingCount + " 张表");
        }

        log.info("所有分片表验证通过");
    }

    private boolean validateTableExists(String tableName) {
        try {
            if (!tableExists(tableName)) {
                log.error("验证失败：表 {} 不存在", tableName);
                return false;
            }
            return true;
        } catch (Exception e) {
            log.error("验证表存在性时出错: {}", tableName, e);
            return false;
        }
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
