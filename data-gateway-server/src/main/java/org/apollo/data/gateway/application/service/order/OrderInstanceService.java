package org.apollo.data.gateway.application.service.order;

import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 订单实例 服务类
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:15
 */
public interface OrderInstanceService {

    Page<OrderInstanceVO> page(Page<?> page, OrderInstanceDTO orderInstanceDto);

    OrderInstanceVO getById(Long id);

    boolean deleteById(Long id);

    void exportData(OrderInstanceDTO orderInstanceDto, HttpServletResponse response);
}
