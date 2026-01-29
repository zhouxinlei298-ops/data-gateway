package org.apollo.data.gateway.infrastructure.mapper;

import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflowTask;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p>
 * 订单工作流任务 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Mapper
public interface OrderWorkflowTaskMapper extends BaseMapper<OrderWorkflowTask> {

}
