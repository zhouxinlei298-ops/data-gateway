package org.apollo.data.gateway.infrastructure.framework.executor;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.*;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.CompiledMappingPlan;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingPlanCompiler;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingPlanExecutor;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.gateway.common.entity.ResponseFieldData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * description: 字段映射数据转换执行器
 * <p>
 * 责任：处理源API到目标API的请求数据转换
 * <p>
 * 主要功能：
 * <ul>
 *   <li>字段映射：根据配置的字段映射关系，将源API的请求字段映射到目标API的请求字段</li>
 *   <li>数据转换：支持JSON、OBJECT、JSON_ARRAY等类型的数据转换</li>
 *   <li>Schema应用：根据目标API的Schema定义，构建符合要求的请求结构</li>
 *   <li>加密处理：支持对转换后的数据进行加密</li>
 * </ul>
 * <p>
 * 转换流程：
 * <ol>
 *   <li>构建基础请求数据（目标API信息、URL、请求头等）</li>
 *   <li>加载字段映射配置</li>
 *   <li>获取源API的请求数据</li>
 *   <li>根据字段映射进行数据转换</li>
 *   <li>应用目标API的Schema定义</li>
 *   <li>根据配置决定是否加密</li>
 * </ol>
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:54:53
 */
@Slf4j
@Component
public class DataTransformFieldMappingExecutor extends AbstractDataTransformExecutor {

    @Autowired
    private FieldMappingRepository fieldMappingRepository;
    @Autowired
    private MappingPlanCompiler mappingPlanCompiler;
    @Autowired
    private MappingPlanExecutor mappingPlanExecutor;
    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;

    /**
     * 转换请求数据
     * <p>
     * 根据字段映射配置，将源API的请求数据转换为目标API的请求数据
     *
     * @param exchange           请求上下文
     * @param applicationApiData 应用API数据（包含应用和API信息）
     * @param transformTask      数据转换任务配置
     * @return 转换后的任务 RPC 调用上下文
     */
    @Override
    public TaskRpcInvocation transformRequest(ServerApiDataExchange exchange,
                                              ApplicationAPIData applicationApiData,
                                              TransformTask transformTask) {
        // 步骤1: 构建基础请求数据（目标API信息、URL、请求头等）
        TaskRpcInvocation invocation = buildBaseTaskRpcInvocation(exchange, transformTask);
        TaskRpcRequest taskRequestData = invocation.getRpcRequest();

        // 步骤2: 获取字段映射配置
        List<FieldMapping> fieldMappingList = getOrLoadFieldMappingList(exchange, transformTask.getRequestMappingId());
        ArgumentAssert.notEmpty(fieldMappingList, "{}请求数据转换已开启，缺失字段映射关系，请检查配置", transformTask.getTaskName());

        // 步骤3: 获取源API的请求数据
        RequestBodyData requestSchemaBodyData = getRequestSchemaBody(exchange);

        // 步骤4: 根据字段映射进行数据转换,包装请求数据
        SchemaFieldTypeEnum schemaBodyType = requestSchemaBodyData.getBodyType();
        Object requestSchemaBody = requestSchemaBodyData.getBody();

        CompiledMappingPlan mappingPlan = getOrCompileMappingPlan(
                exchange,
                transformTask.getRequestMappingId(),
                fieldMappingList);
        Object transformBodyData = mappingPlanExecutor.execute(requestSchemaBody, schemaBodyType, mappingPlan);

        ApiData targetApiData = invocation.getTargetApiData();
        String targetRequestDataSchema = targetApiData.getRequestDataSchema();
        RequestBodyData targetRequestBody = dataSchemaDefinitionResolver.resolveTargetRequestBody(
                targetRequestDataSchema,
                transformBodyData);
        // 步骤5: 设置各种格式的请求体
        String encryptedParam = exchange.getRequestDataParam().getParam();
        RequestBodyData sourceDecryptBody = getSourceDecryptRequestBody(exchange);

        setRequestBody(taskRequestData, TaskBodyRoleEnum.ORIGINAL, encryptedParam, SchemaFieldTypeEnum.STRING);
        setRequestBody(taskRequestData, TaskBodyRoleEnum.ORIGINAL_DECRYPT,
                sourceDecryptBody.getBody(), sourceDecryptBody.getBodyType());
        setRequestBody(taskRequestData, TaskBodyRoleEnum.BODY, targetRequestBody.getBody(), targetRequestBody.getBodyType());

        // 步骤6: 根据配置决定是否加密
        if (Boolean.TRUE.equals(transformTask.getRequestShouldReEncrypt())) {
            ApplicationData targetApplicationData = invocation.getTargetApplicationData();
            String encryptedData = encryptBody(targetRequestBody.getBody(), targetApplicationData);
            setRequestBody(taskRequestData, TaskBodyRoleEnum.RE_ENCRYPT, encryptedData, SchemaFieldTypeEnum.STRING);
        }
        log.debug("请求字段映射执行完成: taskId={}, taskName={}, executor={}, requestMappingId={}, fieldCount={}, bodyType={}, reEncrypt={}",
                transformTask.getTaskId(),
                transformTask.getTaskName(),
                type().getMessage(),
                transformTask.getRequestMappingId(),
                fieldMappingList.size(),
                schemaBodyType,
                transformTask.getRequestShouldReEncrypt());
        return invocation;
    }

    /**
     * 转换响应数据
     * <p>
     * 根据响应Schema字段定义，将目标API的响应数据映射为标准格式
     *
     * @param exchange             请求上下文
     * @param taskResponseData     任务响应数据
     * @param responseSchemaFields 响应Schema字段定义
     * @return 映射后的响应数据Map
     */
    @Override
    public Object transformResponse(ServerApiDataExchange exchange,
                                    TransformTask transformTask,
                                    TaskResponseData taskResponseData,
                                    List<ResponseFieldData> responseSchemaFields) {
        Object data = taskResponseData.getData();
        if (ObjectUtils.isEmpty(data)) {
            return data;
        }
        ArgumentAssert.notNull(responseSchemaFields, "响应体结构字段集合配置为空");

        List<FieldMapping> fieldMappingList = getOrLoadFieldMappingList(exchange, transformTask.getResponseMappingId());
        ArgumentAssert.notEmpty(fieldMappingList, "{}响应数据转换已开启，缺失字段映射关系，请检查配置", transformTask.getTaskName());
        Object responseTransformed = transformResponseBody(exchange, transformTask, data, fieldMappingList);
        log.debug("响应字段映射执行完成: taskId={}, taskName={}, executor={}, responseMappingId={}, fieldCount={}",
                transformTask.getTaskId(),
                transformTask.getTaskName(),
                type().getMessage(),
                transformTask.getResponseMappingId(),
                fieldMappingList.size());
        return responseTransformed;
    }

    /**
     * 返回执行器类型
     *
     * @return FIELD_MAPPING - 字段映射转换执行器
     */
    @Override
    public DataTransformEnum type() {
        return DataTransformEnum.FIELD_MAPPING;
    }

    private List<FieldMapping> getOrLoadFieldMappingList(ServerApiDataExchange exchange, Long mappingId) {
        Map<String, List<FieldMapping>> cache = getRequestScopedCache(
                exchange,
                GatewayConstant.GATEWAY_FIELD_MAPPING_CACHE);
        String cacheKey = String.valueOf(mappingId);
        return cache.computeIfAbsent(cacheKey, key -> fieldMappingRepository.listByMappingId(mappingId));
    }

    private CompiledMappingPlan getOrCompileMappingPlan(ServerApiDataExchange exchange,
                                                        Long mappingId,
                                                        List<FieldMapping> fieldMappingList) {
        Map<String, CompiledMappingPlan> cache = getRequestScopedCache(
                exchange,
                GatewayConstant.GATEWAY_COMPILED_MAPPING_PLAN_CACHE);
        String cacheKey = String.valueOf(mappingId);
        return cache.computeIfAbsent(cacheKey, key -> mappingPlanCompiler.compile(mappingId, fieldMappingList));
    }

    private SchemaFieldTypeEnum resolveResponseBodyType(Object data) {
        if (data instanceof List<?> || data instanceof JsonNode jsonNode && jsonNode.isArray()) {
            return SchemaFieldTypeEnum.JSON_ARRAY;
        }
        if (data instanceof String text && text.stripLeading().startsWith("[")) {
            return SchemaFieldTypeEnum.JSON_ARRAY;
        }
        return SchemaFieldTypeEnum.JSON;
    }

    private Object transformResponseBody(ServerApiDataExchange exchange,
                                         TransformTask transformTask,
                                         Object data,
                                         List<FieldMapping> fieldMappingList) {
        CompiledMappingPlan mappingPlan = getOrCompileMappingPlan(
                exchange,
                transformTask.getResponseMappingId(),
                fieldMappingList);
        return mappingPlanExecutor.execute(data, resolveResponseBodyType(data), mappingPlan);
    }

}
