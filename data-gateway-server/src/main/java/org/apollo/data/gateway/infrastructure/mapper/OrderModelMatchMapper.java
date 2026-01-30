package org.apollo.data.gateway.infrastructure.mapper;

import org.apollo.data.gateway.infrastructure.entity.order.OrderModelMatch;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p>
 * 订单模型匹配 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-30 15:54:53
 */
@Mapper
public interface OrderModelMatchMapper extends BaseMapper<OrderModelMatch> {

}
