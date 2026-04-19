package org.apollo.data.gateway.domain.convert.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderModelMatch;
import org.apollo.data.gateway.domain.model.vo.order.OrderModelMatchVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import java.util.List;

/**
 * <p>
 * 订单模型匹配 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-30 15:54:53
 */
@Mapper
public interface OrderModelMatchConvert {

    OrderModelMatchConvert INSTANCE = Mappers.getMapper(OrderModelMatchConvert.class);

    /**
     * orderModelMatchDto转换为OrderModelMatch
     *
     * @param orderModelMatchDto 订单模型匹配DTO对象
     * @return OrderModelMatch
     */
    OrderModelMatch convertOrderModelMatch(OrderModelMatchDTO orderModelMatchDto);

    /**
     * orderModelMatchSaveDto转换为OrderModelMatch
     *
     * @param orderModelMatchSaveDto 订单模型匹配保存对象
     * @return OrderModelMatch
     */
    OrderModelMatch convertOrderModelMatch(OrderModelMatchSaveDTO orderModelMatchSaveDto);

    /**
     * orderModelMatchUpdateDto转换为OrderModelMatch
     *
     * @param orderModelMatchUpdateDto 订单模型匹配更新对象
     * @return OrderModelMatch
     */
    OrderModelMatch convertOrderModelMatch(OrderModelMatchUpdateDTO orderModelMatchUpdateDto);

    /**
     * OrderModelMatch转换为OrderModelMatchVO
     *
     * @param orderModelMatch 订单模型匹配DTO对象
     * @return OrderModelMatchVO
     */
    OrderModelMatchVO convertOrderModelMatchVo(OrderModelMatch orderModelMatch);

    /**
     * orderModelMatch列表转换为OrderModelMatchVO列表
     *
     * @param orderModelMatchList 订单模型匹配列表
     * @return List<OrderModelMatchVO>
     */
    List<OrderModelMatchVO> convertOrderModelMatchVoList(List<OrderModelMatch> orderModelMatchList);

    /**
     * 订单模型匹配分页对象转换为OrderModelMatchVO分页对象
     *
     * @param orderModelMatchPage 订单模型匹配分页对象
     * @return Page<OrderModelMatchVO>
     */
    Page<OrderModelMatchVO> convertOrderModelMatchVoPage(Page<OrderModelMatch> orderModelMatchPage);
}
