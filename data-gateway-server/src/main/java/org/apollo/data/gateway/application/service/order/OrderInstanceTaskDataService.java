package org.apollo.data.gateway.application.service.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTaskData;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskDataVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/**
 * <p>
 * 订单实例任务数据 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-29 10:25:06
 */
public interface OrderInstanceTaskDataService {


    /**
    * 订单实例任务数据分页条件查询
    * @param page 分页入参
    * @param orderInstanceTaskDataDto: 订单实例任务数据DTO分页查询对象
    * @return Page<OrderInstanceTaskDataVO>
    */
    Page<OrderInstanceTaskDataVO> page(Page<OrderInstanceTaskData> page, OrderInstanceTaskDataDTO orderInstanceTaskDataDto);

}
