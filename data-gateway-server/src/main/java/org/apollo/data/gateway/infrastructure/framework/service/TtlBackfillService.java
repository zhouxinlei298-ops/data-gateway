package org.apollo.data.gateway.infrastructure.framework.service;

import com.github.sparkzxl.alarm.entity.AlarmRequest;
import com.github.sparkzxl.alarm.enums.MessageSubType;
import com.github.sparkzxl.alarm.send.AlarmClient;
import com.mongodb.bulk.BulkWriteResult;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * TTL 基准字段回填服务
 *
 * <p>承载 TTL 存量治理的完整能力：</p>
 * <ul>
 *   <li>存量概览统计（各集合总数与基准字段缺失数）</li>
 *   <li>同步回填（脚本/运维场景，{@code POST /admin/migration/backfill-ttl-fields}）</li>
 *   <li>异步回填与进度查询（管理页面场景，{@code /admin/migration/ttl/*}）</li>
 * </ul>
 *
 * <p>回填规则 {@link #TTL_BACKFILL_SPECS}：五个集合统一以 createdAt 为 TTL 基准
 * （与 {@code MongoIndexAutoConfig} 一致），历史文档缺失基准字段时按 fallbackFields
 * 顺序取第一个非空时间回填，全部缺失时以回填执行时间兜底。回填幂等：仅处理基准字段
 * 为 null 的文档，可重复执行。</p>
 *
 * @author zhouxinlei
 * @since 2026-12-19
 */
@Slf4j
@Component
public class TtlBackfillService {

    /**
     * 单个集合回填规则：targetField 为 TTL 索引基准时间字段
     */
    public record TtlBackfillSpec(String collectionName, String targetField, List<String> fallbackFields) {
    }

    /**
     * 单集合存量统计：total 为集合估算总数，missingBaseline 为基准字段缺失文档数
     */
    public record TtlCollectionStat(String collectionName, String baselineField, long total, long missingBaseline) {
    }

    /**
     * 单集合回填结果
     */
    public record TtlBackfillOutcome(String collectionName, long scanned, long filled) {
    }

    /**
     * 回填进度快照（页面轮询返回体）：state 取值 IDLE/RUNNING/SUCCESS/FAILED
     */
    public record BackfillStatus(String state, String currentCollection, long scanned, long filled,
                                 long startAt, long endAt, String error, List<TtlBackfillOutcome> outcomes) {
    }

    public static final List<TtlBackfillSpec> TTL_BACKFILL_SPECS = List.of(
            new TtlBackfillSpec("workflow_instance", "createdAt", List.of("startedAt", "updatedAt")),
            new TtlBackfillSpec("workflow_node_instance", "createdAt", List.of("startedAt", "updatedAt")),
            new TtlBackfillSpec("workflow_node_record", "createdAt", List.of("startedAt", "updatedAt")),
            new TtlBackfillSpec("transform_task_instance", "createdAt", List.of("expireAt", "updatedAt")),
            new TtlBackfillSpec("transform_task_log", "createdAt", List.of("expireAt", "requestTime")));

    private static final int BATCH_SIZE = 500;

    private final MongoTemplate mongoTemplate;
    private final AlarmClient alarmClient;
    private final ExecutorService backfillExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "ttl-backfill-worker");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * 回填运行标志：保证同一时刻只有一个回填任务
     */
    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile String state = "IDLE";
    private volatile String currentCollection = "";
    private volatile long scannedTotal = 0L;
    private volatile long filledTotal = 0L;
    private volatile long startAt = 0L;
    private volatile long endAt = 0L;
    private volatile String errorMessage = "";
    private final List<TtlBackfillOutcome> outcomes = Collections.synchronizedList(new ArrayList<>());

    public TtlBackfillService(@Autowired(required = false) MongoTemplate mongoTemplate,
                              @Autowired(required = false) AlarmClient alarmClient) {
        this.mongoTemplate = mongoTemplate;
        this.alarmClient = alarmClient;
    }

    /**
     * 集合存量概览：五个集合并行统计总数（估算）与基准字段缺失数
     */
    public List<TtlCollectionStat> overview() {
        MongoTemplate template = requireMongoTemplate();
        List<CompletableFuture<TtlCollectionStat>> futures = TTL_BACKFILL_SPECS.stream()
                .map(spec -> CompletableFuture.supplyAsync(() -> stat(template, spec)))
                .toList();
        return futures.stream().map(CompletableFuture::join).toList();
    }

    private TtlCollectionStat stat(MongoTemplate template, TtlBackfillSpec spec) {
        long total = template.getCollection(spec.collectionName()).estimatedDocumentCount();
        long missing = template.getCollection(spec.collectionName())
                .countDocuments(new Document(spec.targetField(), null));
        return new TtlCollectionStat(spec.collectionName(), spec.targetField(), total, missing);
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
            throw new IllegalStateException("TTL回填任务正在运行中，请勿重复触发");
        }
        resetProgress();
        state = "RUNNING";
        startAt = System.currentTimeMillis();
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
        List<TtlBackfillOutcome> outcomeSnapshot;
        synchronized (outcomes) {
            outcomeSnapshot = List.copyOf(outcomes);
        }
        return new BackfillStatus(state, currentCollection, scannedTotal, filledTotal,
                startAt, endAt, errorMessage, outcomeSnapshot);
    }

    private void runBackfill() {
        try {
            String summary = execute();
            log.info("===== 异步TTL基准字段回填完成 =====\n{}", summary);
        } catch (Exception e) {
            state = "FAILED";
            errorMessage = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            log.error("异步TTL回填任务失败", e);
        } finally {
            endAt = System.currentTimeMillis();
            running.set(false);
        }
    }

    private String execute() {
        outcomes.clear();
        scannedTotal = 0L;
        filledTotal = 0L;
        errorMessage = "";
        long start = System.currentTimeMillis();
        StringBuilder summary = new StringBuilder("TTL基准字段回填结果:\n");
        for (TtlBackfillSpec spec : TTL_BACKFILL_SPECS) {
            currentCollection = spec.collectionName();
            TtlBackfillOutcome outcome = backfillCollection(requireMongoTemplate(), spec);
            outcomes.add(outcome);
            scannedTotal += outcome.scanned();
            filledTotal += outcome.filled();
            summary.append(String.format("%s: 扫描 %d 条, 回填 %d 条%s\n",
                    spec.collectionName(), outcome.scanned(), outcome.filled(),
                    outcome.filled() > 0 ? "" : "（无需处理）"));
        }
        endAt = System.currentTimeMillis();
        currentCollection = "";
        state = "SUCCESS";
        summary.append(String.format("耗时: %dms", endAt - start));
        sendNotice(summary.toString());
        return summary.toString();
    }

    /**
     * 按规格回填单个集合：_id 升序游标分批扫描基准字段为 null 的文档并批量回填
     */
    private TtlBackfillOutcome backfillCollection(MongoTemplate template, TtlBackfillSpec spec) {
        long scanned = 0L;
        long filled = 0L;
        Object lastId = null;
        Date fallbackNow = new Date();
        while (true) {
            Criteria criteria = lastId == null
                    ? Criteria.where(spec.targetField()).isNull()
                    : Criteria.where("_id").gt(lastId).and(spec.targetField()).isNull();
            Query query = new Query(criteria)
                    .with(Sort.by(Sort.Direction.ASC, "_id"))
                    .limit(BATCH_SIZE);
            spec.fallbackFields().forEach(query.fields()::include);
            List<Document> batch = template.find(query, Document.class, spec.collectionName());
            if (batch.isEmpty()) {
                break;
            }
            scanned += batch.size();
            BulkOperations operations = template.bulkOps(BulkOperations.BulkMode.UNORDERED, spec.collectionName());
            for (Document doc : batch) {
                Date value = firstNonNullDate(doc, spec.fallbackFields());
                operations.updateOne(
                        Query.query(Criteria.where("_id").is(doc.get("_id"))),
                        new Update().set(spec.targetField(), value != null ? value : fallbackNow));
            }
            BulkWriteResult result = operations.execute();
            filled += result.getModifiedCount();
            lastId = batch.get(batch.size() - 1).get("_id");
            log.info("TTL回填 {} 批次处理 {} 条, 累计回填 {} 条", spec.collectionName(), batch.size(), filled);
            if (batch.size() < BATCH_SIZE) {
                break;
            }
        }
        return new TtlBackfillOutcome(spec.collectionName(), scanned, filled);
    }

    /**
     * 按 fallback 顺序取第一个 Date 类型的字段值，全部缺失时返回 null 由调用方兜底
     */
    private Date firstNonNullDate(Document doc, List<String> fields) {
        for (String field : fields) {
            Object value = doc.get(field);
            if (value instanceof Date date) {
                return date;
            }
        }
        return null;
    }

    private void sendNotice(String summary) {
        if (alarmClient == null) {
            log.info("未配置告警客户端，跳过TTL回填通知");
            return;
        }
        try {
            AlarmRequest request = new AlarmRequest();
            request.setTitle("TTL基准字段回填通知");
            request.setContent("> " + summary.replace("\n", "\n> "));
            request.setAtAll(false);
            alarmClient.designatedRobotSend("business", MessageSubType.MARKDOWN, request);
        } catch (Exception e) {
            log.warn("发送TTL回填通知失败", e);
        }
    }

    private MongoTemplate requireMongoTemplate() {
        if (mongoTemplate == null) {
            throw new IllegalStateException("MongoDB未启用，无法执行TTL存量治理操作");
        }
        return mongoTemplate;
    }

    private void resetProgress() {
        outcomes.clear();
        scannedTotal = 0L;
        filledTotal = 0L;
        errorMessage = "";
        currentCollection = "";
        endAt = 0L;
    }

    @PreDestroy
    public void shutdown() {
        backfillExecutor.shutdownNow();
    }
}
