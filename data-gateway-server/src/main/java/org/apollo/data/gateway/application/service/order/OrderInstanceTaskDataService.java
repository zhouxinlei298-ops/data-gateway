package org.apollo.data.gateway.application.service.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTaskData;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskDataVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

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


    /**
     * 订单实例任务数据集合条件查询
     * @param orderInstanceTaskDataDto: 订单实例任务数据DTO查询对象
     * @return List<OrderInstanceTaskDataVO>
     */
    List<OrderInstanceTaskDataVO> list(OrderInstanceTaskDataDTO orderInstanceTaskDataDto);


    /**
     * 根据id查询订单实例任务数据
     * @param id id
     * @return OrderInstanceTaskDataVO
     */
    OrderInstanceTaskDataVO getById(Long id);

    /**
     * 新增订单实例任务数据
     * @param orderInstanceTaskDataSaveDto 订单实例任务数据新增DTO
     * @return boolean
     */
     boolean save(OrderInstanceTaskDataSaveDTO orderInstanceTaskDataSaveDto);


    /**
     * 修改订单实例任务数据
     * @param orderInstanceTaskDataUpdateDto 订单实例任务数据修改DTO
     * @return boolean
     */
     boolean updateById(OrderInstanceTaskDataUpdateDTO orderInstanceTaskDataUpdateDto);


    /**
     * 根据id删除订单实例任务数据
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
      * @param orderInstanceTaskDataDto 订单实例任务数据导出DTO
      * @param response http response
      */
     void exportData(OrderInstanceTaskDataDTO orderInstanceTaskDataDto, HttpServletResponse response);
}
