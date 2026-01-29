package org.apollo.data.gateway.domain.convert;

import org.apollo.data.gateway.infrastructure.entity.order.OrderInstance;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import java.util.List;

/**
 * <p>
 * 订单实例 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:15
 */
@Mapper
public interface OrderInstanceConvert {

    OrderInstanceConvert INSTANCE = Mappers.getMapper(OrderInstanceConvert.class);

    /**
     * orderInstanceDto转换为OrderInstance
     *
     * @param orderInstanceDto 订单实例DTO对象
     * @return OrderInstance
     */
    OrderInstance convertOrderInstance(OrderInstanceDTO orderInstanceDto);

    /**
     * orderInstanceSaveDto转换为OrderInstance
     *
     * @param orderInstanceSaveDto 订单实例保存对象
     * @return OrderInstance
     */
    OrderInstance convertOrderInstance(OrderInstanceSaveDTO orderInstanceSaveDto);

    /**
     * orderInstanceUpdateDto转换为OrderInstance
     *
     * @param orderInstanceUpdateDto 订单实例更新对象
     * @return OrderInstance
     */
    OrderInstance convertOrderInstance(OrderInstanceUpdateDTO orderInstanceUpdateDto);

    /**
     * OrderInstance转换为OrderInstanceVO
     *
     * @param orderInstance 订单实例DTO对象
     * @return OrderInstanceVO
     */
    OrderInstanceVO convertOrderInstanceVo(OrderInstance orderInstance);

    /**
     * orderInstance列表转换为OrderInstanceVO列表
     *
     * @param orderInstanceList 订单实例列表
     * @return List<OrderInstanceVO>
     */
    List<OrderInstanceVO> convertOrderInstanceVoList(List<OrderInstance> orderInstanceList);

    /**
     * 订单实例分页对象转换为OrderInstanceVO分页对象
     *
     * @param orderInstancePage 订单实例分页对象
     * @return Page<OrderInstanceVO>
     */
    Page<OrderInstanceVO> convertOrderInstanceVoPage(Page<OrderInstance> orderInstancePage);
}
