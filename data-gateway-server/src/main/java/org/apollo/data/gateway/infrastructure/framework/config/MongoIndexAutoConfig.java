package org.apollo.data.gateway.infrastructure.framework.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.AlarmPushLogEntity;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeRecordDocument;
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
 *   <li>alarm_push_log - 告警推送日志，20秒后过期</li>
 *   <li>transform_task_instance - 转换任务实例，45天后过期</li>
 *   <li>transform_task_log - 转换任务日志，45天后过期</li>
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
     *   <li>依次为三个集合创建索引</li>
     *   <li>记录执行结果</li>
     * </ol>
     * </p>
     */
    @PostConstruct
    public void createTtlIndexes() {
        // 检查MongoDB是否启用
        if (mongoTemplate == null) {
            log.info("MongoDB未启用，跳过TTL索引创建");
            return;
        }

        try {
            // 创建各个集合的TTL索引
            // 告警推送日志：20秒后过期，用于临时数据
            createIndex(AlarmPushLogEntity.class, "alarm_push_log_expireAt_ttl_idx", "expireAt", 30, TimeUnit.DAYS);

            // 转换任务实例：45天后过期，长期数据
            createIndex(TransformTaskInstanceDocument.class, "transform_task_instance_expireAt_ttl_idx", "expireAt", 45, TimeUnit.DAYS);

            // 转换任务日志：45天后过期，长期数据
            createIndex(TransformTaskLogDocument.class, "transform_task_log_expireAt_ttl_idx", "expireAt", 45, TimeUnit.DAYS);

            log.info("MongoDB TTL索引创建成功");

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
     * 创建索引（如果不存在或配置不匹配）
     *
     * @param entityClass 实体类，用于确定要操作的集合
     * @param indexName   索引名称，必须是唯一的
     * @param fieldName   索引字段名称，通常是"expireAt"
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
                log.info("创建索引 {} 成功", indexName);
            } else {
                // 索引已存在且配置正确，跳过创建
                log.info("索引 {} 已存在，跳过创建", indexName);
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
                log.info("创建{}复合索引 {} 成功", unique ? "唯一" : "", indexName);
            } else {
                log.info("复合索引 {} 已存在，跳过创建", indexName);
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
            // 获取集合
            var collection = mongoTemplate.getCollection(collectionName);
            // 获取所有索引
            var indexes = collection.listIndexes();

            // 遍历所有索引
            for (Document index : indexes) {
                // 找到目标索引
                if (indexName.equals(index.getString("name"))) {
                    // 检查是否是TTL索引
                    if (index.containsKey("expireAfterSeconds")) {
                        // 计算期望的过期时间（秒）
                        long expectedSeconds = timeUnit.toSeconds(expireTime);
                        // 获取实际的过期时间（秒）
                        long actualSeconds = ((Number) index.get("expireAfterSeconds")).longValue();

                        // 比较过期时间
                        if (actualSeconds == expectedSeconds) {
                            // 索引存在且配置正确
                            log.info("索引 {} 已存在且配置正确", indexName);
                            return true;
                        } else {
                            // 索引存在但配置不匹配，先删除现有索引
                            log.warn("索引 {} 存在但配置不匹配（期望={}秒，实际={}秒），删除现有索引",
                                    indexName, expectedSeconds, actualSeconds);
                            try {
                                // 删除现有索引
                                mongoTemplate.indexOps(collectionName).dropIndex(indexName);
                                log.info("索引 {} 删除成功，将重新创建", indexName);
                                return false;
                            } catch (Exception e) {
                                log.error("删除索引 {} 失败", indexName, e);
                                return false;
                            }
                        }
                    } else {
                        // 索引存在但不是TTL索引，需要删除重建
                        log.warn("索引 {} 存在但不是TTL索引，删除现有索引", indexName);
                        try {
                            // 删除现有索引
                            mongoTemplate.indexOps(collectionName).dropIndex(indexName);
                            log.info("索引 {} 删除成功，将重新创建", indexName);
                            return false;
                        } catch (Exception e) {
                            log.error("删除索引 {} 失败", indexName, e);
                            return false;
                        }
                    }
                }
            }
            // 索引不存在
            return false;
        } catch (Exception e) {
            // 检查过程中出错，保守起见返回false（需要创建）
            log.warn("检查索引 {} 失败", indexName, e);
            return false;
        }
    }
}
