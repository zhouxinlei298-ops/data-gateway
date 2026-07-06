package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.StrUtil;
import com.github.sparkzxl.core.json.JsonUtils;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 工作流短期幂等服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Service
public class WorkflowIdempotentService {

    private static final Duration IDEMPOTENT_TTL = Duration.ofSeconds(30);

    private final RedisTemplate<String, Object> redisTemplate;
    private final WorkflowMetricsService metricsService;

    /**
     * 构造幂等服务，注入 Redis 模板；监控服务可选注入，缺失时不影响主流程。
     *
     * @param redisTemplate:  Redis 模板
     * @param metricsService: 工作流监控服务，可为 {@code null}
     */
    public WorkflowIdempotentService(RedisTemplate<String, Object> redisTemplate,
                                     @Autowired(required = false) WorkflowMetricsService metricsService) {
        this.redisTemplate = redisTemplate;
        this.metricsService = metricsService;
    }

    /**
     * 尝试按业务标识抢占幂等锁：使用 {@code setIfAbsent} 写入实例信息，TTL 内仅首个请求成功。
     * <p>抢占成功返回 acquired=true；失败时读取已存在实例ID并记录冲突指标。</p>
     *
     * @param tenantId:           租户ID
     * @param workflowKey:        工作流键
     * @param workflowVersion:    工作流版本
     * @param businessKeyCode:    业务键编码
     * @param businessKeyValue:   业务键值
     * @param workflowInstanceId: 当前请求生成的工作流实例ID
     * @param businessObjectName: 业务对象名称
     * @return 幂等抢占结果，acquired 标识是否抢占成功
     */
    public WorkflowIdempotentResult tryAcquire(String tenantId,
                                               String workflowKey,
                                               Integer workflowVersion,
                                               String businessKeyCode,
                                               String businessKeyValue,
                                               String workflowInstanceId,
                                               String businessObjectName) {
        String key = buildKey(tenantId, workflowKey, workflowVersion, businessKeyCode, businessKeyValue);
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("workflowInstanceId", workflowInstanceId);
        value.put("status", "CREATING");
        value.put("businessObjectName", businessObjectName);
        value.put("createdAt", LocalDateTime.now().toString());
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key, JsonUtils.getJson().toJson(value), IDEMPOTENT_TTL);
        if (Boolean.TRUE.equals(acquired)) {
            return new WorkflowIdempotentResult(true, workflowInstanceId, key);
        }
        Object existing = redisTemplate.opsForValue().get(key);
        String existingWorkflowInstanceId = resolveWorkflowInstanceId(existing);
        metricsService.recordIdempotentConflict("redis");
        return new WorkflowIdempotentResult(false, existingWorkflowInstanceId, key);
    }

    /**
     * 释放幂等锁，删除指定 Redis 键。键为 {@code null} 时安全跳过。
     *
     * @param key: 幂等锁对应的 Redis 键
     */
    public void release(String key) {
        if (key != null) {
            redisTemplate.delete(key);
        }
    }

    /**
     * 释放当前请求持有的工作流幂等锁。
     * <p>仅当前请求真实抢占到幂等锁时才被视为锁持有者；释放后清空上下文中的 Redis key 与锁归属标记，
     * 避免多个过滤器兜底释放时重复删除和重复记录。</p>
     *
     * @param context 工作流运行期上下文
     * @return 实际释放的 Redis key；无需释放时返回 {@code null}
     */
    public String releaseHeldLock(WorkflowRuntimeContext context) {
        if (context == null || !context.isLockHolder() || context.getIdempotentRedisKey() == null) {
            return null;
        }
        String redisKey = context.getIdempotentRedisKey();
        release(redisKey);
        context.setIdempotentRedisKey(null);
        context.setLockHolder(false);
        return redisKey;
    }

    /**
     * 按租户、工作流与业务标识拼接幂等锁 Redis 键。
     *
     * @param tenantId:         租户ID
     * @param workflowKey:      工作流键
     * @param workflowVersion:  工作流版本
     * @param businessKeyCode:  业务键编码
     * @param businessKeyValue: 业务键值
     * @return 幂等锁 Redis 键
     */
    private String buildKey(String tenantId,
                            String workflowKey,
                            Integer workflowVersion,
                            String businessKeyCode,
                            String businessKeyValue) {
        return StrUtil.format(CacheKeyDefinition.WORKFLOW_IDEMPOTENT,
                tenantId, workflowKey, workflowVersion, businessKeyCode, businessKeyValue);
    }

    /**
     * 从已存在的幂等值中解析工作流实例ID，兼容 Map 与 JSON 字符串两种存储形态。
     *
     * @param existing: Redis 中已存在的幂等值
     * @return 解析出的工作流实例ID；为空或无法解析时返回 {@code null}
     */
    @SuppressWarnings("unchecked")
    private String resolveWorkflowInstanceId(Object existing) {
        if (existing == null) {
            return null;
        }
        if (existing instanceof Map<?, ?> map) {
            Object id = map.get("workflowInstanceId");
            return id == null ? null : String.valueOf(id);
        }
        Map<String, Object> value = JsonUtils.getJson().toMap(String.valueOf(existing), Object.class);
        Object id = value.get("workflowInstanceId");
        return id == null ? null : String.valueOf(id);
    }

    /**
     * 幂等抢占结果。
     *
     * @param acquired:           是否抢占成功
     * @param workflowInstanceId: 关联的工作流实例ID（抢占成功为本请求生成值，失败为已存在值）
     * @param redisKey:           幂等锁对应的 Redis 键，用于成功后释放
     */
    public record WorkflowIdempotentResult(boolean acquired, String workflowInstanceId, String redisKey) {
    }
}
