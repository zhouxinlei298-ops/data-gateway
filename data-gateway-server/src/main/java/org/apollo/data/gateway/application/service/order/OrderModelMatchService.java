package org.apollo.data.gateway.application.service.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderModelMatch;
import org.apollo.data.gateway.domain.model.vo.order.OrderModelMatchVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import jakarta.servlet.http.HttpServletResponse;

/**
 * <p>
 * 订单模型匹配 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-30 15:54:53
 */
public interface OrderModelMatchService {


    /**
    * 订单模型匹配分页条件查询
    * @param page 分页入参
    * @param orderModelMatchDto: 订单模型匹配DTO分页查询对象
    * @return Page<OrderModelMatchVO>
    */
    Page<OrderModelMatchVO> page(Page<OrderModelMatch> page, OrderModelMatchDTO orderModelMatchDto);


    /**
     * 订单模型匹配集合条件查询
     * @param orderModelMatchDto: 订单模型匹配DTO查询对象
     * @return List<OrderModelMatchVO>
     */
    List<OrderModelMatchVO> list(OrderModelMatchDTO orderModelMatchDto);


    /**
     * 根据id查询订单模型匹配
     * @param id id
     * @return OrderModelMatchVO
     */
    OrderModelMatchVO getById(Long id);

    /**
     * 新增订单模型匹配
     * @param orderModelMatchSaveDto 订单模型匹配新增DTO
     * @return boolean
     */
     boolean save(OrderModelMatchSaveDTO orderModelMatchSaveDto);


    /**
     * 修改订单模型匹配
     * @param orderModelMatchUpdateDto 订单模型匹配修改DTO
     * @return boolean
     */
     boolean updateById(OrderModelMatchUpdateDTO orderModelMatchUpdateDto);


    /**
     * 根据id删除订单模型匹配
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
      * @param orderModelMatchDto 订单模型匹配导出DTO
      * @param response http response
      */
     void exportData(OrderModelMatchDTO orderModelMatchDto, HttpServletResponse response);
}
