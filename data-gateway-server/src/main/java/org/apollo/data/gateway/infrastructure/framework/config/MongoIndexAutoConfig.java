package org.apollo.data.gateway.infrastructure.framework.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.*;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

import java.util.concurrent.TimeUnit;

/**
 * MongoDB索引配置
 * <p>支持的集合：
 * <ul>
 *   <li>transform_task_instance - 转换任务实例，以 createdAt 为基准，365天后过期</li>
 *   <li>transform_task_log - 转换任务日志，以 createdAt 为基准，365天后过期</li>
 *   <li>workflow_instance - 工作流实例，以 createdAt 为基准，365天后过期</li>
 *   <li>workflow_node_instance - 工作流节点实例，以 createdAt 为基准，365天后过期</li>
 *   <li>workflow_node_record - 工作流节点记录，以 createdAt 为基准，365天后过期</li>
 * </ul>
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-04-10
 */
@Slf4j
@Configuration
public class MongoIndexAutoConfig {

    /**
     * 运行期数据统一保留天数：由 TTL 索引按基准时间字段滚动清理过期文档
     */
    private static final long RUNTIME_DATA_RETENTION_DAYS = 365;

    /**
     * MongoDB模板注入
     * 如果MongoDB未启用，则为null
     */
    @Autowired(required = false)
    private MongoTemplate mongoTemplate;

    /**
     * 应用启动时自动创建TTL索引
     *
     * <p>执行顺序：
     * <ol>
     *   <li>检查MongoTemplate是否可用</li>
     *   <li>依次为两个集合创建索引</li>
     *   <li>记录执行结果</li>
     * </ol>
     * </p>
     */
    @PostConstruct
    public void createTtlIndexes() {
        // 检查MongoDB是否启用
        if (mongoTemplate == null) {
            log.debug("MongoDB未启用，跳过TTL索引创建");
            return;
        }

        try {
            // 创建各个集合的TTL索引
            // 转换任务实例：以 createdAt 为基准，365天后过期
            createIndex(TransformTaskInstanceDocument.class, "transform_task_instance_createdAt_ttl_idx", "createdAt", RUNTIME_DATA_RETENTION_DAYS, TimeUnit.DAYS);

            // 转换任务日志：以 createdAt 为基准，365天后过期
            createIndex(TransformTaskLogDocument.class, "transform_task_log_createdAt_ttl_idx", "createdAt", RUNTIME_DATA_RETENTION_DAYS, TimeUnit.DAYS);

            // ========== Workflow TTL 索引：以 createdAt 为基准，统一保留 365 天 ==========
            createIndex(WorkflowInstanceDocument.class, "workflow_instance_createdAt_ttl_idx", "createdAt", RUNTIME_DATA_RETENTION_DAYS, TimeUnit.DAYS);
            createIndex(WorkflowNodeInstanceDocument.class, "workflow_node_instance_createdAt_ttl_idx", "createdAt", RUNTIME_DATA_RETENTION_DAYS, TimeUnit.DAYS);
            createIndex(WorkflowNodeRecordDocument.class, "workflow_node_record_createdAt_ttl_idx", "createdAt", RUNTIME_DATA_RETENTION_DAYS, TimeUnit.DAYS);

            // 基准字段迁移：删除旧的 expireAt TTL 索引（transform 系列），避免新旧基准并存
            dropObsoleteIndexes();

            log.debug("MongoDB TTL索引创建成功");

            // 分页查询复合索引：tenantId + createdAt DESC
            // 解决分页查询慢的问题：避免内存排序，索引自带排序顺序
            createCompoundIndex(
                    TransformTaskInstanceDocument.class,
                    "transform_task_instance_tenant_createdAt_idx",
                    new String[]{"tenantId", "createdAt"},
                    new Sort.Direction[]{Sort.Direction.ASC, Sort.Direction.DESC}
            );

            // ========== TransformTaskLog 索引 ==========
            createCompoundIndex(
                    TransformTaskLogDocument.class,
                    "transform_task_log_tenant_instance_idx",
                    new String[]{"tenantId", "instanceId"},
                    new Sort.Direction[]{Sort.Direction.ASC, Sort.Direction.ASC}
            );
            createSimpleIndex(TransformTaskLogDocument.class,
                    "transform_task_log_taskId_idx", "taskId");

            // ========== Workflow 索引 ==========
            createUniqueCompoundIndex(
                    WorkflowInstanceDocument.class,
                    "workflow_instance_biz_unique_idx",
                    new String[]{"tenantId", "workflowKey", "workflowVersion", "businessKeyCode", "businessKeyValue"},
                    new Sort.Direction[]{Sort.Direction.ASC, Sort.Direction.ASC, Sort.Direction.ASC, Sort.Direction.ASC, Sort.Direction.ASC}
            );
            createCompoundIndex(
                    WorkflowInstanceDocument.class,
                    "workflow_instance_tenant_status_idx",
                    new String[]{"tenantId", "workflowKey", "status", "createdAt"},
                    new Sort.Direction[]{Sort.Direction.ASC, Sort.Direction.ASC, Sort.Direction.ASC, Sort.Direction.DESC}
            );
            createCompoundIndex(
                    WorkflowInstanceDocument.class,
                    "workflow_instance_business_key_idx",
                    new String[]{"tenantId", "businessKeyCode", "businessKeyValue"},
                    new Sort.Direction[]{Sort.Direction.ASC, Sort.Direction.ASC, Sort.Direction.ASC}
            );
            createCompoundIndex(
                    WorkflowInstanceDocument.class,
                    "workflow_instance_business_name_idx",
                    new String[]{"tenantId", "businessObjectName"},
                    new Sort.Direction[]{Sort.Direction.ASC, Sort.Direction.ASC}
            );
            createUniqueCompoundIndex(
                    WorkflowNodeInstanceDocument.class,
                    "workflow_node_instance_unique_idx",
                    new String[]{"workflowInstanceId", "nodeKey"},
                    new Sort.Direction[]{Sort.Direction.ASC, Sort.Direction.ASC}
            );
            createCompoundIndex(
                    WorkflowNodeInstanceDocument.class,
                    "workflow_node_instance_status_idx",
                    new String[]{"tenantId", "workflowInstanceId", "status"},
                    new Sort.Direction[]{Sort.Direction.ASC, Sort.Direction.ASC, Sort.Direction.ASC}
            );
            // 补偿对账查询索引：status + startedAt，支撑定时扫描超时 RUNNING 节点
            createCompoundIndex(
                    WorkflowNodeInstanceDocument.class,
                    "workflow_node_instance_reconcile_idx",
                    new String[]{"status", "startedAt"},
                    new Sort.Direction[]{Sort.Direction.ASC, Sort.Direction.ASC}
            );
            createUniqueCompoundIndex(
                    WorkflowNodeRecordDocument.class,
                    "workflow_node_record_task_instance_unique_idx",
                    new String[]{"taskInstanceId"},
                    new Sort.Direction[]{Sort.Direction.ASC}
            );
            createCompoundIndex(
                    WorkflowNodeRecordDocument.class,
                    "workflow_node_record_node_history_idx",
                    new String[]{"tenantId", "workflowInstanceId", "nodeKey", "createdAt"},
                    new Sort.Direction[]{Sort.Direction.ASC, Sort.Direction.ASC, Sort.Direction.ASC, Sort.Direction.DESC}
            );
        } catch (Exception e) {
            log.error("创建MongoDB索引失败", e);
        }
    }

    /**
     * 退役废弃索引：transform 系列 TTL 基准已迁移到 createdAt，
     * 旧的 expireAt TTL 索引在启动时删除，避免新旧基准并存造成保留语义混乱
     */
    private void dropObsoleteIndexes() {
        dropIndexIfExists("transform_task_instance", "transform_task_instance_expireAt_ttl_idx");
        dropIndexIfExists("transform_task_log", "transform_task_log_expireAt_ttl_idx");
    }

    private void dropIndexIfExists(String collectionName, String indexName) {
        try {
            mongoTemplate.indexOps(collectionName).dropIndex(indexName);
            log.info("废弃TTL索引 {}.{} 已删除", collectionName, indexName);
        } catch (Exception e) {
            // 索引不存在等异常视为已退役
            log.debug("废弃TTL索引 {} 无需删除", indexName);
        }
    }

    /**
     * 创建索引（如果不存在或配置不匹配）
     *
     * @param entityClass 实体类，用于确定要操作的集合
     * @param indexName   索引名称，必须是唯一的
     * @param fieldName   基准时间字段名称
     * @param expireTime  过期时间数值
     * @param timeUnit    时间单位（SECONDS、DAYS等）
     */
    private void createIndex(Class<?> entityClass, String indexName, String fieldName, long expireTime, TimeUnit timeUnit) {
        try {
            // 获取集合名称
            String collectionName = mongoTemplate.getCollectionName(entityClass);

            // 检查索引是否存在且配置正确
            if (!indexExists(collectionName, indexName, expireTime, timeUnit)) {
                // 创建新索引
                Index index = new Index()
                        // 在指定字段上创建升序索引
                        .on(fieldName, Sort.Direction.ASC)
                        // 设置索引名称
                        .named(indexName)
                        // 设置TTL过期时间
                        .expire(expireTime, timeUnit);

                // 创建索引
                mongoTemplate.indexOps(entityClass).createIndex(index);
                log.debug("创建索引 {} 成功", indexName);
            } else {
                // 索引已存在且配置正确，跳过创建
                log.debug("索引 {} 已存在，跳过创建", indexName);
            }
        } catch (Exception e) {
            // 记录创建失败的索引
            log.warn("创建索引 {} 失败", indexName, e);
        }
    }

    /**
     * 创建单字段索引（如果不存在）
     */
    private void createSimpleIndex(Class<?> entityClass, String indexName, String fieldName) {
        createCompoundIndex(entityClass, indexName, new String[]{fieldName}, new Sort.Direction[]{Sort.Direction.ASC});
    }

    /**
     * 创建复合索引（如果不存在）
     *
     * @param entityClass 实体类，用于确定集合
     * @param indexName   索引名称
     * @param fieldNames  索引字段名称数组
     * @param directions  排序方向数组
     */
    private void createCompoundIndex(Class<?> entityClass, String indexName, String[] fieldNames, Sort.Direction[] directions) {
        createCompoundIndex(entityClass, indexName, fieldNames, directions, false);
    }

    /**
     * 创建唯一复合索引（如果不存在）
     */
    private void createUniqueCompoundIndex(Class<?> entityClass, String indexName, String[] fieldNames, Sort.Direction[] directions) {
        createCompoundIndex(entityClass, indexName, fieldNames, directions, true);
    }

    private void createCompoundIndex(Class<?> entityClass, String indexName, String[] fieldNames, Sort.Direction[] directions, boolean unique) {
        try {
            String collectionName = mongoTemplate.getCollectionName(entityClass);
            boolean exists = false;
            var collection = mongoTemplate.getCollection(collectionName);
            for (Document index : collection.listIndexes()) {
                if (indexName.equals(index.getString("name"))) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                Index index = new Index().named(indexName);
                if (unique) {
                    index = index.unique();
                }
                for (int i = 0; i < fieldNames.length; i++) {
                    index = index.on(fieldNames[i], directions[i]);
                }
                mongoTemplate.indexOps(entityClass).createIndex(index);
                log.debug("创建{}复合索引 {} 成功", unique ? "唯一" : "", indexName);
            } else {
                log.debug("复合索引 {} 已存在，跳过创建", indexName);
            }
        } catch (Exception e) {
            log.warn("创建复合索引 {} 失败", indexName, e);
        }
    }

    /**
     * 检查索引是否存在且配置正确
     *
     * @param collectionName 集合名称
     * @param indexName      要检查的索引名称
     * @param expireTime     期望的过期时间
     * @param timeUnit       时间单位
     * @return true表示索引存在且配置正确，false表示需要创建或重建
     */
    private boolean indexExists(String collectionName, String indexName, long expireTime, TimeUnit timeUnit) {
        try {
            var indexes = mongoTemplate.getCollection(collectionName).listIndexes();
            for (Document index : indexes) {
                if (!indexName.equals(index.getString("name"))) {
                    continue;
                }
                // 找到目标索引：校验TTL配置；校验过程中的类型异常交由外层统一兜底
                return handleMatchingIndex(collectionName, indexName, index, expireTime, timeUnit);
            }
            // 索引不存在
            return false;
        } catch (Exception e) {
            // 检查过程中出错，保守起见返回false（需要创建）
            log.warn("检查索引 {} 失败", indexName, e);
            return false;
        }
    }

    /**
     * 校验名字匹配的现有索引：TTL配置正确返回true，否则删除旧索引并返回false
     *
     * <p>expireAfterSeconds 缺失以外的类型异常不在此捕获，向上交由 {@link #indexExists} 的外层
     * catch 统一处理，保持与原实现一致的错误语义与日志。
     */
    private boolean handleMatchingIndex(String collectionName, String indexName, Document index,
                                        long expireTime, TimeUnit timeUnit) {
        if (!index.containsKey("expireAfterSeconds")) {
            // 索引存在但不是TTL索引，需要删除重建
            log.warn("索引 {} 存在但不是TTL索引，删除现有索引", indexName);
            return dropStaleIndex(collectionName, indexName);
        }
        // 计算期望与实际的过期时间（秒）
        long expectedSeconds = timeUnit.toSeconds(expireTime);
        long actualSeconds = ((Number) index.get("expireAfterSeconds")).longValue();
        if (actualSeconds == expectedSeconds) {
            // 索引存在且配置正确
            log.debug("索引 {} 已存在且配置正确", indexName);
            return true;
        }
        // 索引存在但配置不匹配，先删除现有索引
        log.warn("索引 {} 存在但配置不匹配（期望={}秒，实际={}秒），删除现有索引",
                indexName, expectedSeconds, actualSeconds);
        return dropStaleIndex(collectionName, indexName);
    }

    /**
     * 删除配置不匹配的现有索引；无论删除成功与否均返回false，表示需要重建
     */
    private boolean dropStaleIndex(String collectionName, String indexName) {
        try {
            mongoTemplate.indexOps(collectionName).dropIndex(indexName);
            log.debug("索引 {} 删除成功，将重新创建", indexName);
        } catch (Exception e) {
            log.error("删除索引 {} 失败", indexName, e);
        }
        return false;
    }
}
