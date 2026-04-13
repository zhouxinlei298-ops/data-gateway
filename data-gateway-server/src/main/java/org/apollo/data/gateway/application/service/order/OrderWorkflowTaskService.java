package org.apollo.data.gateway.application.service.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflowTask;
import org.apollo.data.gateway.domain.model.vo.order.OrderWorkflowTaskVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowTaskDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import jakarta.servlet.http.HttpServletResponse;

/**
 * <p>
 * 订单工作流任务 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
public interface OrderWorkflowTaskService {


    /**
    * 订单工作流任务分页条件查询
    * @param page 分页入参
    * @param orderWorkflowTaskDto: 订单工作流任务DTO分页查询对象
    * @return Page<OrderWorkflowTaskVO>
    */
    Page<OrderWorkflowTaskVO> page(Page<OrderWorkflowTask> page, OrderWorkflowTaskDTO orderWorkflowTaskDto);


    /**
     * 订单工作流任务集合条件查询
     * @param orderWorkflowTaskDto: 订单工作流任务DTO查询对象
     * @return List<OrderWorkflowTaskVO>
     */
    List<OrderWorkflowTaskVO> list(OrderWorkflowTaskDTO orderWorkflowTaskDto);


    /**
     * 根据id查询订单工作流任务
     * @param id id
     * @return OrderWorkflowTaskVO
     */
    OrderWorkflowTaskVO getById(Long id);

    /**
     * 新增订单工作流任务
     * @param orderWorkflowTaskSaveDto 订单工作流任务新增DTO
     * @return boolean
     */
     boolean save(OrderWorkflowTaskSaveDTO orderWorkflowTaskSaveDto);


    /**
     * 修改订单工作流任务
     * @param orderWorkflowTaskUpdateDto 订单工作流任务修改DTO
     * @return boolean
     */
     boolean updateById(OrderWorkflowTaskUpdateDTO orderWorkflowTaskUpdateDto);


    /**
     * 根据id删除订单工作流任务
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
      * @param orderWorkflowTaskDto 订单工作流任务导出DTO
      * @param response http response
      */
     void exportData(OrderWorkflowTaskDTO orderWorkflowTaskDto, HttpServletResponse response);
}
