package org.apollo.data.gateway.domain.repository.task;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;

import java.util.List;

/**
 * <p>
 * 数据转换任务表 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface TransformTaskRepository extends IService<TransformTask> {

    /**
     * 根据任务ID查询数据转换任务
     *
     * @param taskId 任务ID
     * @return TransformTask
     */
    TransformTask getByTaskId(String taskId);

    /**
     * 根据应用ID和API模型编码查询数据转换任务列表
     *
     * @param appId     应用ID
     * @param modelCode API模型编码
     * @return List<TransformTask>
     */
    List<TransformTask> listByAppIdAndModelCode(String appId, String modelCode);

    /**
     * 根据API模型编码查询数据转换任务列表。
     *
     * @param modelCode API模型编码
     * @return List<TransformTask>
     */
    List<TransformTask> listByModelCode(String modelCode);

    /**
     * 清除数据转换任务列表缓存
     *
     * @param appId     应用ID
     * @param modelCode API模型编码
     */
    void clearTransformTaskListCache(String appId, String modelCode);

    void deleteByTenantId(String tenantId);
}
