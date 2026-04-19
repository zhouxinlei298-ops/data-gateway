package org.apollo.data.gateway.domain.convert.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflowTask;
import org.apollo.data.gateway.domain.model.vo.order.OrderWorkflowTaskVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowTaskDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import java.util.List;

/**
 * <p>
 * 订单工作流任务 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Mapper
public interface OrderWorkflowTaskConvert {

    OrderWorkflowTaskConvert INSTANCE = Mappers.getMapper(OrderWorkflowTaskConvert.class);

    /**
     * orderWorkflowTaskDto转换为OrderWorkflowTask
     *
     * @param orderWorkflowTaskDto 订单工作流任务DTO对象
     * @return OrderWorkflowTask
     */
    OrderWorkflowTask convertOrderWorkflowTask(OrderWorkflowTaskDTO orderWorkflowTaskDto);

    /**
     * orderWorkflowTaskSaveDto转换为OrderWorkflowTask
     *
     * @param orderWorkflowTaskSaveDto 订单工作流任务保存对象
     * @return OrderWorkflowTask
     */
    OrderWorkflowTask convertOrderWorkflowTask(OrderWorkflowTaskSaveDTO orderWorkflowTaskSaveDto);

    /**
     * orderWorkflowTaskUpdateDto转换为OrderWorkflowTask
     *
     * @param orderWorkflowTaskUpdateDto 订单工作流任务更新对象
     * @return OrderWorkflowTask
     */
    OrderWorkflowTask convertOrderWorkflowTask(OrderWorkflowTaskUpdateDTO orderWorkflowTaskUpdateDto);

    /**
     * OrderWorkflowTask转换为OrderWorkflowTaskVO
     *
     * @param orderWorkflowTask 订单工作流任务DTO对象
     * @return OrderWorkflowTaskVO
     */
    OrderWorkflowTaskVO convertOrderWorkflowTaskVo(OrderWorkflowTask orderWorkflowTask);

    /**
     * orderWorkflowTask列表转换为OrderWorkflowTaskVO列表
     *
     * @param orderWorkflowTaskList 订单工作流任务列表
     * @return List<OrderWorkflowTaskVO>
     */
    List<OrderWorkflowTaskVO> convertOrderWorkflowTaskVoList(List<OrderWorkflowTask> orderWorkflowTaskList);

    /**
     * 订单工作流任务分页对象转换为OrderWorkflowTaskVO分页对象
     *
     * @param orderWorkflowTaskPage 订单工作流任务分页对象
     * @return Page<OrderWorkflowTaskVO>
     */
    Page<OrderWorkflowTaskVO> convertOrderWorkflowTaskVoPage(Page<OrderWorkflowTask> orderWorkflowTaskPage);
}
