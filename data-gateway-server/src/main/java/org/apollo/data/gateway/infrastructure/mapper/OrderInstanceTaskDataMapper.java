package org.apollo.data.gateway.infrastructure.mapper;

import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTaskData;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p>
 * 订单实例任务数据 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-29 10:25:06
 */
@Mapper
public interface OrderInstanceTaskDataMapper extends BaseMapper<OrderInstanceTaskData> {

}
