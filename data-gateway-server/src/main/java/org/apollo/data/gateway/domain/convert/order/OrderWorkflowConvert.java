package org.apollo.data.gateway.domain.convert.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflow;
import org.apollo.data.gateway.domain.model.vo.order.OrderWorkflowVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import java.util.List;

/**
 * <p>
 * 订单工作流 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Mapper
public interface OrderWorkflowConvert {

    OrderWorkflowConvert INSTANCE = Mappers.getMapper(OrderWorkflowConvert.class);

    /**
     * orderWorkflowDto转换为OrderWorkflow
     *
     * @param orderWorkflowDto 订单工作流DTO对象
     * @return OrderWorkflow
     */
    OrderWorkflow convertOrderWorkflow(OrderWorkflowDTO orderWorkflowDto);

    /**
     * orderWorkflowSaveDto转换为OrderWorkflow
     *
     * @param orderWorkflowSaveDto 订单工作流保存对象
     * @return OrderWorkflow
     */
    OrderWorkflow convertOrderWorkflow(OrderWorkflowSaveDTO orderWorkflowSaveDto);

    /**
     * orderWorkflowUpdateDto转换为OrderWorkflow
     *
     * @param orderWorkflowUpdateDto 订单工作流更新对象
     * @return OrderWorkflow
     */
    OrderWorkflow convertOrderWorkflow(OrderWorkflowUpdateDTO orderWorkflowUpdateDto);

    /**
     * OrderWorkflow转换为OrderWorkflowVO
     *
     * @param orderWorkflow 订单工作流DTO对象
     * @return OrderWorkflowVO
     */
    OrderWorkflowVO convertOrderWorkflowVo(OrderWorkflow orderWorkflow);

    /**
     * orderWorkflow列表转换为OrderWorkflowVO列表
     *
     * @param orderWorkflowList 订单工作流列表
     * @return List<OrderWorkflowVO>
     */
    List<OrderWorkflowVO> convertOrderWorkflowVoList(List<OrderWorkflow> orderWorkflowList);

    /**
     * 订单工作流分页对象转换为OrderWorkflowVO分页对象
     *
     * @param orderWorkflowPage 订单工作流分页对象
     * @return Page<OrderWorkflowVO>
     */
    Page<OrderWorkflowVO> convertOrderWorkflowVoPage(Page<OrderWorkflow> orderWorkflowPage);
}
