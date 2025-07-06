package org.apollo.data.gateway.domain.repository.task;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;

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
}
