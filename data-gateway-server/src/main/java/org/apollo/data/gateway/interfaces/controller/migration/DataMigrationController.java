package org.apollo.data.gateway.interfaces.controller.migration;

import com.github.sparkzxl.alarm.entity.AlarmRequest;
import com.github.sparkzxl.alarm.enums.MessageSubType;
import com.github.sparkzxl.alarm.send.AlarmClient;
import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.web.annotation.ResponseResult;
import com.google.common.collect.Maps;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.apollo.data.gateway.infrastructure.framework.service.TtlBackfillService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 数据迁移控制器
 * 通过 REST 接口触发，将 MySQL 数据全量迁移到 MongoDB
 * <p>
 * 启用方式：配置 migration.enabled=true
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/migration")
@ConditionalOnProperty(name = "migration.enabled", havingValue = "true")
@RequiredArgsConstructor
public class DataMigrationController {

    /**
     * MySQL 全量迁移的批量写入大小
     */
    private static final int BATCH_SIZE = 500;

    /**
     * MySQL 中存在但 MongoDB Entity 中没有的字段，迁移时跳过
     */
    private static final List<String> EXCLUDED_FIELDS = new ArrayList<String>() {{
        add("month");
        add("rpcTypeName");
        add("requestFormatName");
        add("requestMethodName");
        add("month");
    }};
    private final JdbcTemplate jdbcTemplate;
    private final MongoTemplate mongoTemplate;
    private final TtlBackfillService ttlBackfillService;
    @Autowired(required = false)
    private final AlarmClient alarmClient;

    /**
     * 全量迁移
     * POST /admin/migration/run
     */
    @PostMapping("/run")
    public R<String> runMigration() {
        int instanceCount = 0;
        int logCount = 0;
        String result = null;
        AlarmRequest request = new AlarmRequest();
        request.setTitle("数据迁移通知");
        String messageTemplate =
                "> · 任务实例数量：  #{[instanceCount]}\n" +
                        "> · 任务实例日志数量：  #{[logCount]}\n" +
                        "> · 耗时：  <font color=\"#ff4837\">#{[cost]}ms</font>\n" +
                        "> · 迁移状态：  <font color=\"#ff4837\">#{[migrationStatus]}</font>";

        request.setContent(messageTemplate);
        request.setAtAll(true);
        Map<String, Object> variables = Maps.newHashMap();
        long start = System.currentTimeMillis();
        long cost = 0;
        try {
            log.info("===== 开始数据迁移 =====");
            // 迁移分片表
            instanceCount = migrateShardedTable("sys_transform_task_instance", "transform_task_instance");
            logCount = migrateShardedTable("sys_transform_task_log", "transform_task_log");

            cost = System.currentTimeMillis() - start;
            result = String.format(
                    "迁移完成 | 耗时: %dms | transform_task_instance: %d, transform_task_log: %d",
                    cost, instanceCount, logCount
            );
            log.info("===== {} =====", result);
            variables.put("migrationStatus", "成功");
        } catch (Exception e) {
            log.error("迁移失败：{}", e.getMessage());
            variables.put("migrationStatus", "失败");
        }
        variables.put("instanceCount", instanceCount);
        variables.put("cost", cost);
        variables.put("logCount", logCount);
        request.setVariables(variables);
        alarmClient.designatedRobotSend("business", MessageSubType.MARKDOWN, request);
        return R.success(result);
    }

    /**
     * 验证数据完整性
     * POST /admin/migration/verify
     */
    @PostMapping("/verify")
    public R verify() {
        StringBuilder sb = new StringBuilder("数据验证结果:\n");

        verifyShardedTable("sys_transform_task_instance", "transform_task_instance", sb);
        verifyShardedTable("sys_transform_task_log", "transform_task_log", sb);

        return R.success(sb.toString());
    }

    /**
     * 回填历史文档的 TTL 基准时间字段，使存量数据纳入 365 天 TTL 管理
     * POST /admin/migration/backfill-ttl-fields
     * <p>
     * 同步接口（脚本/运维场景）：执行完成才返回摘要文本。
     * 管理页面场景请使用 {@code POST /ttl/backfill-async} + {@code GET /ttl/status}，
     * 避免大数据量下 HTTP 长耗时超时。
     * 幂等：仅处理基准字段为 null 的文档，可重复执行；建议低峰期执行。
     * </p>
     */
    @PostMapping("/backfill-ttl-fields")
    public R<String> backfillTtlFields() {
        log.info("===== 开始回填 TTL 基准字段 =====");
        String summary = ttlBackfillService.backfillSync();
        log.info("===== TTL基准字段回填完成 =====\n{}", summary);
        return R.success(summary);
    }

    /**
     * TTL 存量概览：各集合总数与基准字段缺失文档数
     * GET /admin/migration/ttl/overview
     */
    @GetMapping("/ttl/overview")
    public R<List<TtlBackfillService.TtlCollectionStat>> ttlOverview() {
        return R.success(ttlBackfillService.overview());
    }

    /**
     * 异步触发 TTL 基准字段回填（管理页面场景）
     * POST /admin/migration/ttl/backfill-async
     * <p>立即返回，进度通过 {@code GET /ttl/status} 轮询；重复触发被拒绝并提示运行中。</p>
     */
    @PostMapping("/ttl/backfill-async")
    public R<String> backfillTtlAsync() {
        boolean started = ttlBackfillService.triggerAsync();
        return R.success(started ? "回填任务已启动" : "回填任务已在运行中，请勿重复触发");
    }

    /**
     * 回填进度状态（管理页面轮询）
     * GET /admin/migration/ttl/status
     */
    @GetMapping("/ttl/status")
    public R<TtlBackfillService.BackfillStatus> backfillTtlStatus() {
        return R.success(ttlBackfillService.status());
    }

    /**
     * 迁移单张 MySQL 表 → MongoDB 集合（幂等，支持重复执行）
     */
    private int migrateTable(String mysqlTable, String mongoCollection) {
        log.info("开始迁移: {} → {}", mysqlTable, mongoCollection);
        AtomicInteger total = new AtomicInteger(0);
        List<ReplaceOneModel<org.bson.Document>> batch = new ArrayList<>(BATCH_SIZE);
        ReplaceOptions replaceOptions = new ReplaceOptions().upsert(true);

        jdbcTemplate.query("SELECT * FROM " + mysqlTable, (rs) -> {
            org.bson.Document doc = buildDocumentFromResultSet(rs, mongoCollection);
            Object id = doc.get("_id");
            batch.add(new ReplaceOneModel<>(
                    new org.bson.Document("_id", id), doc, replaceOptions));

            if (batch.size() >= BATCH_SIZE) {
                mongoTemplate.getCollection(mongoCollection).bulkWrite(batch);
                total.addAndGet(batch.size());
                batch.clear();
            }
        });

        // 写入最后一批
        if (!batch.isEmpty()) {
            mongoTemplate.getCollection(mongoCollection).bulkWrite(batch);
            total.addAndGet(batch.size());
        }

        log.info("迁移完成: {} → {}, 共 {} 条", mysqlTable, mongoCollection, total.get());
        return total.get();
    }

    /**
     * 迁移分片表 — 遍历所有分片后缀，合并写入单集合
     */
    private int migrateShardedTable(String logicalTable, String mongoCollection) {
        log.info("开始迁移分片表: {} → {}", logicalTable, mongoCollection);
        int total = 0;

        for (int year = 2025; year <= 2027; year++) {
            for (int month = 1; month <= 12; month++) {
                for (int half = 1; half <= 2; half++) {
                    String suffix = String.format("%d%02d%d", year, month, half);
                    String physicalTable = logicalTable + "_" + suffix;

                    if (!tableExists(physicalTable)) continue;

                    int count = migrateTable(physicalTable, mongoCollection);
                    total += count;
                    log.info("分片 {} → {}, {} 条", physicalTable, mongoCollection, count);
                }
            }
        }
        log.info("分片表迁移完成: {} → {}, 共 {} 条", logicalTable, mongoCollection, total);
        return total;
    }

    /**
     * 将 ResultSet 当前行转为 MongoDB Document
     * 默认值：createdBy/updatedBy=0, createUserName/updateUserName=admin
     */
    private org.bson.Document buildDocumentFromResultSet(ResultSet rs, String mongoCollection) {
        try {
            org.bson.Document doc = new org.bson.Document();
            ResultSetMetaData meta = rs.getMetaData();
            int colCount = meta.getColumnCount();
            for (int i = 1; i <= colCount; i++) {
                String colName = meta.getColumnName(i);
                Object value = rs.getObject(i);
                String fieldName = toCamelCase(colName);
                // 跳过 MySQL 多余字段（分片键、字典翻译字段等）
                if (EXCLUDED_FIELDS.contains(fieldName)) {
                    continue;
                }
                // MySQL id → MongoDB _id，保持 Long 类型而非自动生成 ObjectId
                if ("id".equals(fieldName)) {
                    doc.put("_id", value);
                } else {
                    // 转换INTEGER到Boolean（针对状态字段）
                    value = convertIntegerToBoolean(fieldName, mongoCollection, value);
                    doc.put(fieldName, value);
                }
            }

            // 补充可能缺失的审计字段
            doc.putIfAbsent("createdBy", "0");
            doc.putIfAbsent("updatedBy", "0");
            doc.putIfAbsent("createName", "admin");
            doc.putIfAbsent("updateName", "admin");

            return doc;
        } catch (Exception e) {
            throw new RuntimeException("ResultSet → Document 转换失败", e);
        }
    }

    private boolean tableExists(String tableName) {
        try {
            jdbcTemplate.queryForObject("SELECT 1 FROM " + tableName + " LIMIT 1", Integer.class);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void verifyTable(String mysqlTable, String mongoCollection, StringBuilder sb) {
        try {
            Long mysqlCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + mysqlTable, Long.class);
            long mongoCount = mongoTemplate.getCollection(mongoCollection).countDocuments();
            boolean match = mysqlCount != null && mysqlCount.equals(mongoCount);
            sb.append(String.format("%s → %s: MySQL=%d, MongoDB=%d %s\n",
                    mysqlTable, mongoCollection, mysqlCount != null ? mysqlCount : 0, mongoCount,
                    match ? "OK" : "MISMATCH!"));
        } catch (Exception e) {
            sb.append(String.format("%s → %s: 验证失败 - %s\n", mysqlTable, mongoCollection, e.getMessage()));
        }
    }

    private void verifyShardedTable(String logicalTable, String mongoCollection, StringBuilder sb) {
        long mysqlTotal = 0;
        for (int year = 2025; year <= 2027; year++) {
            for (int month = 1; month <= 12; month++) {
                for (int half = 1; half <= 2; half++) {
                    String suffix = String.format("%d%02d%d", year, month, half);
                    String physicalTable = logicalTable + "_" + suffix;
                    if (!tableExists(physicalTable)) continue;
                    Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + physicalTable, Long.class);
                    if (count != null) mysqlTotal += count;
                }
            }
        }
        long mongoCount = mongoTemplate.getCollection(mongoCollection).countDocuments();
        boolean match = mysqlTotal == mongoCount;
        sb.append(String.format("%s (所有分片) → %s: MySQL=%d, MongoDB=%d %s\n",
                logicalTable, mongoCollection, mysqlTotal, mongoCount,
                match ? "OK" : "MISMATCH!"));
    }

    /**
     * 转换INTEGER到Boolean
     * 将MySQL的INTEGER类型(0/1)转换为Boolean类型
     */
    private Object convertIntegerToBoolean(String fieldName, String mongoCollection, Object value) {
        if (value == null) {
            return null;
        }

        // transform_task_instance集合的status字段不转换（保持Integer类型）
        if ("transform_task_instance".equals(mongoCollection) && "status".equals(fieldName)) {
            return value;
        }

        // 需要转换的Boolean字段列表
        boolean isBooleanField = "status".equals(fieldName);

        if (isBooleanField && value instanceof Integer intValue) {
            return intValue != null && intValue > 0;
        }

        return value;
    }

    private String toCamelCase(String snakeCase) {
        StringBuilder result = new StringBuilder();
        boolean nextUpper = false;
        for (char c : snakeCase.toCharArray()) {
            if (c == '_') {
                nextUpper = true;
            } else {
                if (nextUpper) {
                    result.append(Character.toUpperCase(c));
                    nextUpper = false;
                } else {
                    result.append(c);
                }
            }
        }
        return result.toString();
    }
}
