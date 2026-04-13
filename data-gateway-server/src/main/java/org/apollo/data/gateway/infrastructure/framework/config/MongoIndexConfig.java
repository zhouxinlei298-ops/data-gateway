package org.apollo.data.gateway.infrastructure.framework.config;

import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.AlarmPushLogEntity;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

import jakarta.annotation.PostConstruct;
import java.util.concurrent.TimeUnit;

/**
 * MongoDB索引配置
 * 在应用启动时自动创建TTL索引
 *
 * @author zhouxinlei
 * @since 2026-04-10
 */
@Slf4j
@Configuration
public class MongoIndexConfig {

    @Autowired(required = false)
    private MongoTemplate mongoTemplate;

    @PostConstruct
    public void createTtlIndexes() {
        // 检查MongoDB是否启用
        if (mongoTemplate == null) {
            log.info("MongoDB未启用，跳过TTL索引创建");
            return;
        }

        try {
            // 创建AlarmPushLogEntity的TTL索引（20秒后过期）
            createAlarmPushLogTtlIndex();

            // 创建TransformTaskInstanceDocument的TTL索引（45天后过期）
            createTransformTaskInstanceTtlIndex();

            // 创建TransformTaskLogDocument的TTL索引（45天后过期）
            createTransformTaskLogTtlIndex();

            log.info("MongoDB TTL索引创建成功");
        } catch (Exception e) {
            log.error("创建MongoDB TTL索引失败", e);
        }
    }

    /**
     * 创建数据转换任务实例TTL索引
     */
    private void createTransformTaskInstanceTtlIndex() {
        try {
            Index index = new Index()
                    .on("expireAt", Sort.Direction.ASC)
                    .named("expireAt_ttl_idx")
                    .expire(45, TimeUnit.DAYS);

            mongoTemplate.indexOps(TransformTaskInstanceDocument.class).ensureIndex(index);
            log.info("数据转换任务实例TTL索引创建成功（45天过期）");
        } catch (Exception e) {
            log.warn("创建数据转换任务实例TTL索引失败，索引可能已存在", e);
        }
    }

    /**
     * 创建告警推送日志TTL索引
     */
    private void createAlarmPushLogTtlIndex() {
        try {
            Index index = new Index()
                    .on("expireAt", Sort.Direction.ASC)
                    .named("expireAt_ttl_idx")
                    .expire(30, TimeUnit.DAYS);

            mongoTemplate.indexOps(AlarmPushLogEntity.class).ensureIndex(index);
            log.info("告警推送日志TTL索引创建成功（20秒过期）");
        } catch (Exception e) {
            log.warn("创建告警推送日志TTL索引失败，索引可能已存在", e);
        }
    }

    /**
     * 创建任务调用日志TTL索引
     */
    private void createTransformTaskLogTtlIndex() {
        try {
            Index index = new Index()
                    .on("expireAt", Sort.Direction.ASC)
                    .named("expireAt_ttl_idx")
                    .expire(45, TimeUnit.DAYS);

            mongoTemplate.indexOps(TransformTaskLogDocument.class).ensureIndex(index);
            log.info("任务调用日志TTL索引创建成功（45天过期）");
        } catch (Exception e) {
            log.warn("创建任务调用日志TTL索引失败，索引可能已存在", e);
        }
    }
}
