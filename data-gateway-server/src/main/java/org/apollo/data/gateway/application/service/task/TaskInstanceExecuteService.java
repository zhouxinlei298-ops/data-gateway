package org.apollo.data.gateway.application.service.task;

import com.github.sparkzxl.core.base.result.R;
import org.apollo.data.gateway.domain.model.dto.task.TaskInstanceExecuteDTO;

/**
 * <p>
 * 任务实例执行 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface TaskInstanceExecuteService {

    /**
     * 执行任务实例
     *
     * @param executeDto 任务实例执行对象
     * @return R<Boolean>
     */
    R<Boolean> executeData(TaskInstanceExecuteDTO executeDto);
}
