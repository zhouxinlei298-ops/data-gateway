package org.apollo.data.gateway.application.service.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflow;
import org.apollo.data.gateway.domain.model.vo.order.OrderWorkflowVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * 订单工作流 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
public interface OrderWorkflowService {


    /**
    * 订单工作流分页条件查询
    * @param page 分页入参
    * @param orderWorkflowDto: 订单工作流DTO分页查询对象
    * @return Page<OrderWorkflowVO>
    */
    Page<OrderWorkflowVO> page(Page<OrderWorkflow> page, OrderWorkflowDTO orderWorkflowDto);


    /**
     * 订单工作流集合条件查询
     * @param orderWorkflowDto: 订单工作流DTO查询对象
     * @return List<OrderWorkflowVO>
     */
    List<OrderWorkflowVO> list(OrderWorkflowDTO orderWorkflowDto);


    /**
     * 根据id查询订单工作流
     * @param id id
     * @return OrderWorkflowVO
     */
    OrderWorkflowVO getById(Long id);

    /**
     * 新增订单工作流
     * @param orderWorkflowSaveDto 订单工作流新增DTO
     * @return boolean
     */
     boolean save(OrderWorkflowSaveDTO orderWorkflowSaveDto);


    /**
     * 修改订单工作流
     * @param orderWorkflowUpdateDto 订单工作流修改DTO
     * @return boolean
     */
     boolean updateById(OrderWorkflowUpdateDTO orderWorkflowUpdateDto);


    /**
     * 根据id删除订单工作流
     * @param id id
     * @return boolean
     */
     boolean deleteById(Long id);


    /**
     * Excel导入
     * @param multipartFile 文件
     * @return Integer
     */
     Integer importExcel(MultipartFile multipartFile);


     /**
      * Excel导出
      * @param orderWorkflowDto 订单工作流导出DTO
      * @param response http response
      */
     void exportData(OrderWorkflowDTO orderWorkflowDto, HttpServletResponse response);
}
