package org.apollo.data.gateway.infrastructure.repository.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflowTask;
import org.apollo.data.gateway.infrastructure.mapper.OrderWorkflowTaskMapper;
import org.apollo.data.gateway.domain.repository.order.OrderWorkflowTaskRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 订单工作流任务 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Repository
public class OrderWorkflowTaskRepositoryImpl extends ServiceImpl<OrderWorkflowTaskMapper, OrderWorkflowTask> implements OrderWorkflowTaskRepository {

}
