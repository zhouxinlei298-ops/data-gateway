package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.sparkzxl.core.json.impl.jackson.JacksonImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 工作流节点输入映射服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowNodeInputMappingService {

    private static final ObjectMapper OBJECT_MAPPER = new JacksonImpl().objectMapper;
    private static final TypeReference<Map<String, Object>> MAP_TYPE_REFERENCE = new TypeReference<>() {
    };

    private final WorkflowExpressionExtractor expressionExtractor;

    public Map<String, Object> apply(WorkflowNodeInstanceDocument nodeInstance,
                                     Map<String, Object> defaultInput) {
        Map<String, String> inputMappings = parseInputMappings(nodeInstance.getInputMappings());
        if (MapUtils.isEmpty(inputMappings)) {
            inputMappings = parseInputMappingsFromRetryPolicy(nodeInstance.getRetryPolicy());
        }
        if (MapUtils.isEmpty(inputMappings)) {
            return defaultInput;
        }
        Map<String, Object> mappedInput = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : inputMappings.entrySet()) {
            Object value = expressionExtractor.extract(defaultInput, entry.getValue());
            if (value != null) {
                mappedInput.put(entry.getKey(), value);
            }
        }
        return mappedInput;
    }

    private Map<String, String> parseInputMappings(String inputMappings) {
        if (StringUtils.isBlank(inputMappings)) {
            return Map.of();
        }
        try {
            Map<String, Object> mappingMap = OBJECT_MAPPER.readValue(inputMappings, MAP_TYPE_REFERENCE);
            return normalizeMappingMap(mappingMap);
        } catch (Exception e) {
            log.warn("解析工作流节点输入映射失败，忽略 inputMappings 配置，inputMappings={}", inputMappings, e);
            return Map.of();
        }
    }

    private Map<String, String> parseInputMappingsFromRetryPolicy(String retryPolicy) {
        if (StringUtils.isBlank(retryPolicy)) {
            return Map.of();
        }
        try {
            Map<String, Object> policy = OBJECT_MAPPER.readValue(retryPolicy, MAP_TYPE_REFERENCE);
            Object mappings = policy.get("inputMappings");
            if (!(mappings instanceof Map<?, ?> mappingMap)) {
                return Map.of();
            }
            return normalizeMappingMap(mappingMap);
        } catch (Exception e) {
            log.warn("解析工作流节点输入映射失败，忽略 inputMappings 配置，retryPolicy={}", retryPolicy, e);
            return Map.of();
        }
    }

    private Map<String, String> normalizeMappingMap(Map<?, ?> mappingMap) {
        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : mappingMap.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                result.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
            }
        }
        return result;
    }
}
