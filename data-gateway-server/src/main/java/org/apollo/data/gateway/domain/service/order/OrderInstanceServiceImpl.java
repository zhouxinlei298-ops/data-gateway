package org.apollo.data.gateway.domain.service.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderInstance;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceRepository;
import org.apollo.data.gateway.application.service.order.OrderInstanceService;
import org.apollo.data.gateway.domain.convert.OrderInstanceConvert;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceDTO;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;

import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * 订单实例 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderInstanceServiceImpl implements OrderInstanceService {

    private final OrderInstanceRepository orderInstanceRepository;

    /**
    * 分页条件查询
    * @author zhouxinlei
    * @since 2026-01-28 15:35:15
    * @param orderInstanceDto: 订单实例DTO对象
    * @param page: 分页入参
    * @return Page<OrderInstanceVO>
    */
    @Override
    public Page<OrderInstanceVO> page(Page<OrderInstance> page, OrderInstanceDTO orderInstanceDto) {
        queryPageCheck(orderInstanceDto);
        OrderInstance orderInstance = convertPageQueryOrderInstance(orderInstanceDto);
        QueryWrapper<OrderInstance> queryWrapper = new QueryWrapper<>(orderInstance);
        buildPageQueryWrapper(orderInstance, queryWrapper);
        Page<OrderInstance> orderInstancePage = orderInstanceRepository.page(page, queryWrapper);
        return assignment(convertOrderInstanceVoPage(orderInstancePage));
    }

    /**
     * 分页条件检查
     * @author zhouxinlei
     * @since 2026-01-28 15:35:15
     * @param orderInstanceDto: 订单实例DTO对象
     */
    private void queryPageCheck(OrderInstanceDTO orderInstanceDto) {

    }

    /**
     * 分页查询模型转换
     * @author zhouxinlei
     * @since 2026-01-28 15:35:15
     * @param orderInstanceDto: 订单实例DTO对象
     * @return OrderInstance
     */
     private OrderInstance convertPageQueryOrderInstance(OrderInstanceDTO orderInstanceDto){
        return OrderInstanceConvert.INSTANCE.convertOrderInstance(orderInstanceDto);
    }

    /**
     * 构建分页查询条件
     *
     * @author zhouxinlei
     * @since 2026-01-28 15:35:15
     * @param orderInstance: 订单实例
     * @param queryWrapper: 查询Wrapper
     */
    private void buildPageQueryWrapper(OrderInstance orderInstance, QueryWrapper<OrderInstance> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @author zhouxinlei
     * @since 2026-01-28 15:35:15
     * @param orderInstanceVOPage: 分页显示VO
     * @return Page<OrderInstance>
     */
    private Page<OrderInstanceVO> assignment(Page<OrderInstanceVO> orderInstanceVOPage) {
        orderInstanceVOPage.getRecords().forEach(orderInstanceVO -> {
        });
        return orderInstanceVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @author zhouxinlei
     * @since 2026-01-28 15:35:15
     * @param page: 分页显示VO
     * @return Page<OrderInstance>
     */
     private Page<OrderInstanceVO> convertOrderInstanceVoPage(Page<OrderInstance> page){
        return OrderInstanceConvert.INSTANCE.convertOrderInstanceVoPage(page);
    }


    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        return orderInstanceRepository.removeById(id);
    }

    /**
     * Excel导出
     * @author zhouxinlei
     * @since 2026-01-28 15:35:15
     * @param orderInstanceDto 订单实例导出DTO
     * @param response http response
     */
     @Override
     public void exportData(OrderInstanceDTO orderInstanceDto, HttpServletResponse response){

    }
}

