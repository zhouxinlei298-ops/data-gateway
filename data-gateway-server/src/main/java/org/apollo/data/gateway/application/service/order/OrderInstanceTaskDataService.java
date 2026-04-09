package org.apollo.data.gateway.application.service.order;

import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskDataVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/**
 * 订单实例任务数据 服务类
 *
 * @author zhouxinlei
 * @since 2026-01-29 10:25:06
 */
public interface OrderInstanceTaskDataService {

    Page<OrderInstanceTaskDataVO> page(Page<?> page, OrderInstanceTaskDataDTO orderInstanceTaskDataDto);
}
