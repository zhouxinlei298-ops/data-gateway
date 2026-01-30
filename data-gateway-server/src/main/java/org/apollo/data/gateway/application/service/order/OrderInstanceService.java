package org.apollo.data.gateway.application.service.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderInstance;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * 订单实例 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:15
 */
public interface OrderInstanceService {


    /**
    * 订单实例分页条件查询
    * @param page 分页入参
    * @param orderInstanceDto: 订单实例DTO分页查询对象
    * @return Page<OrderInstanceVO>
    */
    Page<OrderInstanceVO> page(Page<OrderInstance> page, OrderInstanceDTO orderInstanceDto);

    /**
     * 根据id查询订单实例
     * @param id id
     * @return OrderInstanceVO
     */
    OrderInstanceVO getById(Long id);

    /**
     * 根据id删除订单实例
     * @param id id
     * @return boolean
     */
     boolean deleteById(Long id);

     /**
      * Excel导出
      * @param orderInstanceDto 订单实例导出DTO
      * @param response http response
      */
     void exportData(OrderInstanceDTO orderInstanceDto, HttpServletResponse response);

}
