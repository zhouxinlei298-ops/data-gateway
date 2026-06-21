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

    private static final Duration IDEMPOTENT_TTL = Duration.ofMinutes(5);

    private final RedisTemplate<String, Object> redisTemplate;
    private final WorkflowMetricsService metricsService;

    public WorkflowIdempotentService(RedisTemplate<String, Object> redisTemplate,
                                     @Autowired(required = false) WorkflowMetricsService metricsService) {
        this.redisTemplate = redisTemplate;
        this.metricsService = metricsService;
    }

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

    public void release(String key) {
        if (key != null) {
            redisTemplate.delete(key);
        }
    }

    private String buildKey(String tenantId,
                            String workflowKey,
                            Integer workflowVersion,
                            String businessKeyCode,
                            String businessKeyValue) {
        return StrUtil.format(CacheKeyDefinition.WORKFLOW_IDEMPOTENT,
                tenantId, workflowKey, workflowVersion, businessKeyCode, businessKeyValue);
    }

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

    public record WorkflowIdempotentResult(boolean acquired, String workflowInstanceId, String redisKey) {
    }
}
