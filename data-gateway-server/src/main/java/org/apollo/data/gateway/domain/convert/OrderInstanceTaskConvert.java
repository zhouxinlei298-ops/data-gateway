package org.apollo.data.gateway.domain.convert;

import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTask;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import java.util.List;

/**
 * <p>
 * 订单实例任务 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Mapper
public interface OrderInstanceTaskConvert {

    OrderInstanceTaskConvert INSTANCE = Mappers.getMapper(OrderInstanceTaskConvert.class);

    /**
     * orderInstanceTaskDto转换为OrderInstanceTask
     *
     * @param orderInstanceTaskDto 订单实例任务DTO对象
     * @return OrderInstanceTask
     */
    OrderInstanceTask convertOrderInstanceTask(OrderInstanceTaskDTO orderInstanceTaskDto);

    /**
     * orderInstanceTaskSaveDto转换为OrderInstanceTask
     *
     * @param orderInstanceTaskSaveDto 订单实例任务保存对象
     * @return OrderInstanceTask
     */
    OrderInstanceTask convertOrderInstanceTask(OrderInstanceTaskSaveDTO orderInstanceTaskSaveDto);

    /**
     * orderInstanceTaskUpdateDto转换为OrderInstanceTask
     *
     * @param orderInstanceTaskUpdateDto 订单实例任务更新对象
     * @return OrderInstanceTask
     */
    OrderInstanceTask convertOrderInstanceTask(OrderInstanceTaskUpdateDTO orderInstanceTaskUpdateDto);

    /**
     * OrderInstanceTask转换为OrderInstanceTaskVO
     *
     * @param orderInstanceTask 订单实例任务DTO对象
     * @return OrderInstanceTaskVO
     */
    OrderInstanceTaskVO convertOrderInstanceTaskVo(OrderInstanceTask orderInstanceTask);

    /**
     * orderInstanceTask列表转换为OrderInstanceTaskVO列表
     *
     * @param orderInstanceTaskList 订单实例任务列表
     * @return List<OrderInstanceTaskVO>
     */
    List<OrderInstanceTaskVO> convertOrderInstanceTaskVoList(List<OrderInstanceTask> orderInstanceTaskList);

    /**
     * 订单实例任务分页对象转换为OrderInstanceTaskVO分页对象
     *
     * @param orderInstanceTaskPage 订单实例任务分页对象
     * @return Page<OrderInstanceTaskVO>
     */
    Page<OrderInstanceTaskVO> convertOrderInstanceTaskVoPage(Page<OrderInstanceTask> orderInstanceTaskPage);
}
