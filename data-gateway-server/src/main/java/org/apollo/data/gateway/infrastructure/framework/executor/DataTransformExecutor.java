package org.apollo.data.gateway.infrastructure.framework.executor;

import org.apollo.data.gateway.domain.model.RequestData;
import org.apollo.data.gateway.domain.model.TaskRequestData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;

/**
 * description: 数据转换执行器
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:53:16
 */
public interface DataTransformExecutor {

    /**
     * 转换
     *
     * @param exchange           exchange
     * @param applicationApiData 应用API数据信息
     * @param transformTask      转换任务
     * @return TaskRequestData
     */
    TaskRequestData transform(ServerWebDataExchange exchange, ApplicationAPIData applicationApiData, TransformTask transformTask);


    /**
     * 执行器名称
     *
     * @return String
     */
    String named();
}
