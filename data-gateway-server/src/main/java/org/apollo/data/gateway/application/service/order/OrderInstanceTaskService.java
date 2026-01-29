package org.apollo.data.gateway.application.service.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTask;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * 订单实例任务 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
public interface OrderInstanceTaskService {


    /**
    * 订单实例任务分页条件查询
    * @param page 分页入参
    * @param orderInstanceTaskDto: 订单实例任务DTO分页查询对象
    * @return Page<OrderInstanceTaskVO>
    */
    Page<OrderInstanceTaskVO> page(Page<OrderInstanceTask> page, OrderInstanceTaskDTO orderInstanceTaskDto);


    /**
     * 订单实例任务集合条件查询
     * @param orderInstanceTaskDto: 订单实例任务DTO查询对象
     * @return List<OrderInstanceTaskVO>
     */
    List<OrderInstanceTaskVO> list(OrderInstanceTaskDTO orderInstanceTaskDto);


    /**
     * 根据id查询订单实例任务
     * @param id id
     * @return OrderInstanceTaskVO
     */
    OrderInstanceTaskVO getById(Long id);

    /**
     * 新增订单实例任务
     * @param orderInstanceTaskSaveDto 订单实例任务新增DTO
     * @return boolean
     */
     boolean save(OrderInstanceTaskSaveDTO orderInstanceTaskSaveDto);


    /**
     * 修改订单实例任务
     * @param orderInstanceTaskUpdateDto 订单实例任务修改DTO
     * @return boolean
     */
     boolean updateById(OrderInstanceTaskUpdateDTO orderInstanceTaskUpdateDto);


    /**
     * 根据id删除订单实例任务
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
      * @param orderInstanceTaskDto 订单实例任务导出DTO
      * @param response http response
      */
     void exportData(OrderInstanceTaskDTO orderInstanceTaskDto, HttpServletResponse response);
}
