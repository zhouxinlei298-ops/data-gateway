package org.apollo.data.gateway.domain.convert;

import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTaskData;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskDataVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import java.util.List;

/**
 * <p>
 * 订单实例任务数据 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-29 10:25:06
 */
@Mapper
public interface OrderInstanceTaskDataConvert {

    OrderInstanceTaskDataConvert INSTANCE = Mappers.getMapper(OrderInstanceTaskDataConvert.class);

    /**
     * orderInstanceTaskDataDto转换为OrderInstanceTaskData
     *
     * @param orderInstanceTaskDataDto 订单实例任务数据DTO对象
     * @return OrderInstanceTaskData
     */
    OrderInstanceTaskData convertOrderInstanceTaskData(OrderInstanceTaskDataDTO orderInstanceTaskDataDto);

    /**
     * orderInstanceTaskDataSaveDto转换为OrderInstanceTaskData
     *
     * @param orderInstanceTaskDataSaveDto 订单实例任务数据保存对象
     * @return OrderInstanceTaskData
     */
    OrderInstanceTaskData convertOrderInstanceTaskData(OrderInstanceTaskDataSaveDTO orderInstanceTaskDataSaveDto);

    /**
     * orderInstanceTaskDataUpdateDto转换为OrderInstanceTaskData
     *
     * @param orderInstanceTaskDataUpdateDto 订单实例任务数据更新对象
     * @return OrderInstanceTaskData
     */
    OrderInstanceTaskData convertOrderInstanceTaskData(OrderInstanceTaskDataUpdateDTO orderInstanceTaskDataUpdateDto);

    /**
     * OrderInstanceTaskData转换为OrderInstanceTaskDataVO
     *
     * @param orderInstanceTaskData 订单实例任务数据DTO对象
     * @return OrderInstanceTaskDataVO
     */
    OrderInstanceTaskDataVO convertOrderInstanceTaskDataVo(OrderInstanceTaskData orderInstanceTaskData);

    /**
     * orderInstanceTaskData列表转换为OrderInstanceTaskDataVO列表
     *
     * @param orderInstanceTaskDataList 订单实例任务数据列表
     * @return List<OrderInstanceTaskDataVO>
     */
    List<OrderInstanceTaskDataVO> convertOrderInstanceTaskDataVoList(List<OrderInstanceTaskData> orderInstanceTaskDataList);

    /**
     * 订单实例任务数据分页对象转换为OrderInstanceTaskDataVO分页对象
     *
     * @param orderInstanceTaskDataPage 订单实例任务数据分页对象
     * @return Page<OrderInstanceTaskDataVO>
     */
    Page<OrderInstanceTaskDataVO> convertOrderInstanceTaskDataVoPage(Page<OrderInstanceTaskData> orderInstanceTaskDataPage);
}
