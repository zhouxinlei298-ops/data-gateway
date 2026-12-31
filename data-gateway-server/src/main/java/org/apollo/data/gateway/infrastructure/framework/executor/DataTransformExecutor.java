package org.apollo.data.gateway.infrastructure.framework.executor;

import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskResponseData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcInvocation;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.ResponseFieldData;

import java.util.List;

/**
 * description: 数据转换执行器
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:53:16
 */
public interface DataTransformExecutor {

    /**
     * 转换请求参数
     *
     * @param exchange           服务端 API 数据交换对象
     * @param applicationApiData 应用API数据信息
     * @param transformTask      转换任务
     * @return TaskRpcInvocation
     */
    TaskRpcInvocation transformRequest(ServerApiDataExchange exchange,
                                       ApplicationAPIData applicationApiData,
                                       TransformTask transformTask);

    /**
     * 转换响应结果
     *
     * @param exchange             服务端 API 数据交换对象
     * @param taskResponseData     响应数据
     * @param responseSchemaFields API响应字段定义集合
     * @return Object
     */
    Object transformResponse(ServerApiDataExchange exchange,
                             TransformTask transformTask,
                             TaskResponseData taskResponseData,
                             List<ResponseFieldData> responseSchemaFields);

    /**
     * 执行器类型
     *
     * @return DataTransformEnum
     */
    DataTransformEnum type();
}
