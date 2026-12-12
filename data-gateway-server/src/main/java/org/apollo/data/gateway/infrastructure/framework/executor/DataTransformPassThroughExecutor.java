package org.apollo.data.gateway.infrastructure.framework.executor;

import lombok.extern.slf4j.Slf4j;

import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.entity.*;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.ResponseFieldData;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 透传数据转换执行器，不对请求数据做字段映射，直接透传原始数据到目标接口。
 * <p>
 * 在请求方向，仅构建基础请求数据并设置请求体的不同角色格式，不进行字段映射转换；
 * 在响应方向，直接返回目标接口的响应数据，不做任何响应字段转换。
 * 适用于源系统与目标系统数据格式一致、无需字段映射的场景。
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:54:53
 */
@Component
@Slf4j
public class DataTransformPassThroughExecutor extends AbstractDataTransformExecutor {

    /**
     * 透传模式下的请求转换，构建基础请求数据并设置请求体格式，不进行字段映射。
     *
     * @param exchange           服务端API数据交换对象
     * @param applicationApiData 源应用API数据信息
     * @param transformTask      数据转换任务配置
     * @return 构建完成的任务 RPC 调用上下文，包含原始数据透传的请求体
     */
    @Override
    public TaskRpcInvocation transformRequest(ServerApiDataExchange exchange,
                                              ApplicationAPIData applicationApiData,
                                              TransformTask transformTask) {
        // 构建基础请求数据
        TaskRpcInvocation invocation = buildBaseTaskRpcInvocation(exchange, transformTask);
        // 设置请求体的不同格式
        setupRequestBodyFormats(invocation, exchange);
        log.debug("请求透传执行完成: taskId={}, taskName={}, executor={}, reEncrypt={}",
                transformTask.getTaskId(),
                transformTask.getTaskName(),
                type().getMessage(),
                transformTask.getRequestShouldReEncrypt());
        return invocation;
    }

    /**
     * 设置请求体的不同角色格式，包括原始加密参数、解密后请求体、业务请求体和重新加密请求体。
     * <p>
     * 在透传模式下，所有角色格式使用相同的原始数据。如果转换任务配置了重新加密，
     * 则会额外生成RE_ENCRYPT角色的请求体。
     *
     * @param invocation 任务 RPC 调用上下文，用于存储各角色格式的请求体并读取目标配置
     * @param exchange   服务端API数据交换对象，包含源请求参数和解密后的请求体
     */
    protected void setupRequestBodyFormats(TaskRpcInvocation invocation,
                                           ServerApiDataExchange exchange) {
        TaskRpcRequest taskRequestData = invocation.getRpcRequest();
        TransformTask transformTask = invocation.getTransformTask();
        RequestBodyData wrapperRequestBody = getRequestSchemaBody(exchange);
        RequestBodyData sourceDecryptBody = getSourceDecryptRequestBody(exchange);
        String encryptedParam = exchange.getRequestDataParam().getParam();

        setRequestBody(taskRequestData, TaskBodyRoleEnum.ORIGINAL, encryptedParam, SchemaFieldTypeEnum.STRING);
        setRequestBody(taskRequestData, TaskBodyRoleEnum.ORIGINAL_DECRYPT, sourceDecryptBody.getBody(), sourceDecryptBody.getBodyType());

        // 包装请求数据
        SchemaFieldTypeEnum wrapperBodyType = wrapperRequestBody.getBodyType();
        Object wrapperBody = wrapperRequestBody.getBody();
        setRequestBody(taskRequestData, TaskBodyRoleEnum.BODY, wrapperBody, wrapperBodyType);
        // 判断是否重新加密
        if (Boolean.TRUE.equals(transformTask.getRequestShouldReEncrypt())) {
            String encryptedData = encryptBody(wrapperBody, invocation.getTargetApplicationData());
            setRequestBody(taskRequestData, TaskBodyRoleEnum.RE_ENCRYPT, encryptedData, SchemaFieldTypeEnum.STRING);
        }
    }

    /**
     * 透传模式下的响应转换，直接返回目标接口的响应数据，不做任何字段转换。
     * 如果响应数据为空则返回null。
     *
     * @param exchange             服务端API数据交换对象
     * @param taskResponseData     目标接口的响应数据
     * @param responseSchemaFields API响应字段定义集合（透传模式下不使用）
     * @return 目标接口的原始响应数据，响应为空时返回null
     */
    @Override
    public Object transformResponse(ServerApiDataExchange exchange,
                                    TransformTask transformTask,
                                    TaskResponseData taskResponseData,
                                    List<ResponseFieldData> responseSchemaFields) {
        if (ObjectUtils.isEmpty(taskResponseData) || ObjectUtils.isEmpty(taskResponseData.getData())) {
            return null;
        }
        Object passthroughData = taskResponseData.getData();
        log.debug("响应透传执行完成: taskId={}, taskName={}, executor={}",
                transformTask.getTaskId(),
                transformTask.getTaskName(),
                type().getMessage()
        );
        return passthroughData;
    }

    /**
     * 返回透传执行器的类型枚举。
     *
     * @return 始终返回 {@link DataTransformEnum#PASS_THROUGH}
     */
    @Override
    public DataTransformEnum type() {
        return DataTransformEnum.PASS_THROUGH;
    }
}
