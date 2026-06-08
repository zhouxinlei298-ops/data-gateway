package org.apollo.data.gateway.infrastructure.framework.executor;

import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.entity.*;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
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
public class DataTransformPassThroughExecutor extends AbstractDataTransformExecutor {

    /**
     * 透传模式下的请求转换，构建基础请求数据并设置请求体格式，不进行字段映射。
     *
     * @param exchange           服务端API数据交换对象
     * @param applicationApiData 源应用API数据信息
     * @param transformTask      数据转换任务配置
     * @return 构建完成的任务请求数据，包含原始数据透传的请求体
     */
    @Override
    public TaskRequest transformRequest(ServerApiDataExchange exchange, ApplicationAPIData applicationApiData, TransformTask transformTask) {
        // 构建基础请求数据
        TaskRequest taskRequestData = buildBaseTaskRequestData(exchange, transformTask);
        // 设置请求体的不同格式
        setupRequestBodyFormats(taskRequestData, exchange, transformTask);
        return taskRequestData;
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
    public Object transformResponse(ServerApiDataExchange exchange, TaskResponseData taskResponseData, List<ResponseFieldData> responseSchemaFields) {
        if (ObjectUtils.isEmpty(taskResponseData) || ObjectUtils.isEmpty(taskResponseData.getData())) {
            return null;
        }
        return taskResponseData.getData();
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
