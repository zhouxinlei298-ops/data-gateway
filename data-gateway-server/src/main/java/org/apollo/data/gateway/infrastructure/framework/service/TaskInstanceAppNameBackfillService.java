package org.apollo.data.gateway.infrastructure.framework.service;

import com.github.sparkzxl.alarm.entity.AlarmRequest;
import com.github.sparkzxl.alarm.enums.MessageSubType;
import com.github.sparkzxl.alarm.send.AlarmClient;
import com.mongodb.bulk.BulkWriteResult;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 任务实例应用名称回填服务
 *
 * <p>背景：{@code transform_task_instance} 文档的 {@code sourceAppName} 为新增字段，
 * {@code targetAppName} 此前以 {@code @Transient} 标记不落库，存量文档两者均无值；
 * 任务实例列表「应用链路」列依赖这两个字段展示源/目标应用。</p>
 *
 * <p>回填规则：按 taskId 关联 {@code sys_transform_task}（JdbcTemplate 直查，
 * 绕过管理面租户上下文，与迁移控制器同口径），仅回填值为 null 的字段；
 * 任务已被删除的实例跳过并计数。幂等：可重复执行。</p>
 *
 * <p>触发：{@code POST /admin/migration/task-instance-app-name/backfill-async}（异步），
 * 进度查询 {@code GET /admin/migration/task-instance-app-name/status}；
 * 采用分批游标扫描 + bulk 更新模式。</p>
 *
 * @author zhouxinlei
 * @since 2026-12-22
 */
@Slf4j
@Component
public class TaskInstanceAppNameBackfillService {

    private static final int BATCH_SIZE = 500;

    /** 回填进度快照（页面轮询返回体）：state 取值 IDLE/RUNNING/SUCCESS/FAILED */
    public record BackfillStatus(String state, long scanned, long filled, long skippedNoTask,
                                 long startAt, long endAt, String error) {
    }

    /** MySQL 任务表行：taskId -> 源/目标应用名 */
    private record TaskAppNameRow(String sourceAppName, String targetAppName) {
    }

    private final MongoTemplate mongoTemplate;
    private final JdbcTemplate jdbcTemplate;
    private final AlarmClient alarmClient;
    private final ExecutorService backfillExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "task-instance-app-name-backfill-worker");
        thread.setDaemon(true);
        return thread;
    });

    /** 回填运行标志：保证同一时刻只有一个回填任务 */
    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile String state = "IDLE";
    private volatile long scanned = 0L;
    private volatile long filled = 0L;
    private volatile long skippedNoTask = 0L;
    private volatile long startAt = 0L;
    private volatile long endAt = 0L;
    private volatile String errorMessage = "";

    public TaskInstanceAppNameBackfillService(@Autowired(required = false) MongoTemplate mongoTemplate,
                                              @Autowired(required = false) JdbcTemplate jdbcTemplate,
                                              @Autowired(required = false) AlarmClient alarmClient) {
        this.mongoTemplate = mongoTemplate;
        this.jdbcTemplate = jdbcTemplate;
        this.alarmClient = alarmClient;
    }

    /**
     * 触发异步回填（页面场景）
     *
     * @return true=任务已启动；false=已有任务在运行，本次触发被拒绝
     */
    public boolean triggerAsync() {
        if (!running.compareAndSet(false, true)) {
            return false;
        }
        resetProgress();
        state = "RUNNING";
        startAt = System.currentTimeMillis();
        backfillExecutor.submit(this::runBackfill);
        return true;
    }

    /**
     * 同步回填（脚本/运维场景），复用同一进度状态
     *
     * @return 回填摘要文本
     * @throws IllegalStateException 已有任务在运行时抛出
     */
    public String backfillSync() {
        if (!running.compareAndSet(false, true)) {
            throw new IllegalStateException("任务实例应用名称回填正在进行中，请勿重复触发");
        }
        try {
            return execute();
        } catch (RuntimeException e) {
            state = "FAILED";
            errorMessage = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            throw e;
        } finally {
            endAt = System.currentTimeMillis();
            running.set(false);
        }
    }

    /**
     * 当前进度快照（页面轮询）
     */
    public BackfillStatus status() {
        return new BackfillStatus(state, scanned, filled, skippedNoTask, startAt, endAt, errorMessage);
    }

    private void runBackfill() {
        try {
            String summary = execute();
            log.info("===== 异步任务实例应用名称回填完成 =====\n{}", summary);
        } catch (Exception e) {
            state = "FAILED";
            errorMessage = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            log.error("异步任务实例应用名称回填失败", e);
        } finally {
            endAt = System.currentTimeMillis();
            running.set(false);
        }
    }

    private String execute() {
        scanned = 0L;
        filled = 0L;
        skippedNoTask = 0L;
        errorMessage = "";
        long start = System.currentTimeMillis();
        backfillCollection(requireMongoTemplate(), requireJdbcTemplate());
        endAt = System.currentTimeMillis();
        state = "SUCCESS";
        String summary = String.format("任务实例应用名称回填结果: 扫描 %d 条, 回填 %d 条, 任务缺失跳过 %d 条, 耗时 %dms",
                scanned, filled, skippedNoTask, endAt - start);
        sendNotice(summary);
        return summary;
    }

    /**
     * 分批游标扫描应用名称缺失的实例并批量回填；任务已被删除的实例计入 skippedNoTask
     */
    private void backfillCollection(MongoTemplate template, JdbcTemplate jdbc) {
        Object lastId = null;
        while (true) {
            Criteria missing = new Criteria().orOperator(
                    Criteria.where("sourceAppName").isNull(),
                    Criteria.where("targetAppName").isNull());
            Criteria criteria = lastId == null
                    ? missing
                    : new Criteria().andOperator(missing, Criteria.where("_id").gt(lastId));
            Query query = new Query(criteria)
                    .with(Sort.by(Sort.Direction.ASC, "_id"))
                    .limit(BATCH_SIZE);
            query.fields().include("taskId").include("sourceAppName").include("targetAppName");
            List<TransformTaskInstanceDocument> batch = template.find(query, TransformTaskInstanceDocument.class);
            if (batch.isEmpty()) {
                break;
            }
            scanned += batch.size();

            Map<String, TaskAppNameRow> taskRows = loadTaskAppNames(jdbc, batch);
            BulkOperations operations = template.bulkOps(BulkOperations.BulkMode.UNORDERED, TransformTaskInstanceDocument.class);
            boolean hasUpdate = false;
            for (TransformTaskInstanceDocument doc : batch) {
                TaskAppNameRow row = doc.getTaskId() == null ? null : taskRows.get(doc.getTaskId());
                if (row == null) {
                    skippedNoTask++;
                    continue;
                }
                Update update = new Update();
                boolean changed = false;
                if (doc.getSourceAppName() == null && row.sourceAppName() != null) {
                    update.set("sourceAppName", row.sourceAppName());
                    changed = true;
                }
                if (doc.getTargetAppName() == null && row.targetAppName() != null) {
                    update.set("targetAppName", row.targetAppName());
                    changed = true;
                }
                if (!changed) {
                    continue;
                }
                operations.updateOne(Query.query(Criteria.where("_id").is(doc.getId())), update);
                hasUpdate = true;
            }
            if (hasUpdate) {
                BulkWriteResult result = operations.execute();
                filled += result.getModifiedCount();
            }
            lastId = batch.get(batch.size() - 1).getId();
            log.info("任务实例应用名称回填 批次处理 {} 条, 累计回填 {} 条, 任务缺失跳过 {} 条",
                    batch.size(), filled, skippedNoTask);
            if (batch.size() < BATCH_SIZE) {
                break;
            }
        }
    }

    /**
     * 批量查询本批实例对应的任务应用名称（sys_transform_task，task_id 唯一键）
     */
    private Map<String, TaskAppNameRow> loadTaskAppNames(JdbcTemplate jdbc,
                                                         List<TransformTaskInstanceDocument> batch) {
        Set<String> taskIds = new HashSet<>();
        for (TransformTaskInstanceDocument doc : batch) {
            if (doc.getTaskId() != null) {
                taskIds.add(doc.getTaskId());
            }
        }
        Map<String, TaskAppNameRow> rows = new HashMap<>();
        if (taskIds.isEmpty()) {
            return rows;
        }
        String placeholders = String.join(",", Collections.nCopies(taskIds.size(), "?"));
        String sql = "SELECT task_id, source_app_name, target_app_name FROM sys_transform_task"
                + " WHERE task_id IN (" + placeholders + ")";
        jdbc.query(sql, taskIds.toArray(), rs -> {
            rows.put(rs.getString("task_id"),
                    new TaskAppNameRow(rs.getString("source_app_name"), rs.getString("target_app_name")));
        });
        return rows;
    }

    private void sendNotice(String summary) {
        if (alarmClient == null) {
            log.info("未配置告警客户端，跳过任务实例应用名称回填通知");
            return;
        }
        try {
            AlarmRequest request = new AlarmRequest();
            request.setTitle("任务实例应用名称回填通知");
            request.setContent("> " + summary.replace("\n", "\n> "));
            request.setAtAll(false);
            alarmClient.designatedRobotSend("business", MessageSubType.MARKDOWN, request);
        } catch (Exception e) {
            log.warn("发送任务实例应用名称回填通知失败", e);
        }
    }

    private MongoTemplate requireMongoTemplate() {
        if (mongoTemplate == null) {
            throw new IllegalStateException("MongoDB未启用，无法执行任务实例应用名称回填");
        }
        return mongoTemplate;
    }

    private JdbcTemplate requireJdbcTemplate() {
        if (jdbcTemplate == null) {
            throw new IllegalStateException("MySQL数据源未启用，无法执行任务实例应用名称回填");
        }
        return jdbcTemplate;
    }

    private void resetProgress() {
        scanned = 0L;
        filled = 0L;
        skippedNoTask = 0L;
        errorMessage = "";
        endAt = 0L;
    }

    @PreDestroy
    public void shutdown() {
        backfillExecutor.shutdownNow();
    }
}