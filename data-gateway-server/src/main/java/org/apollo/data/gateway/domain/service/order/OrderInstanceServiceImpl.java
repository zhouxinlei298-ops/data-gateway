package org.apollo.data.gateway.domain.service.order;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskDataRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstance;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceRepository;
import org.apollo.data.gateway.application.service.order.OrderInstanceService;
import org.apollo.data.gateway.domain.convert.OrderInstanceConvert;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceDTO;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTask;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTaskData;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;

import javax.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.stream.Collectors;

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
    private final OrderInstanceTaskRepository orderInstanceTaskRepository;
    private final OrderInstanceTaskDataRepository orderInstanceTaskDataRepository;

    /**
     * 分页条件查询
     *
     * @param orderInstanceDto: 订单实例DTO对象
     * @param page:             分页入参
     * @return Page<OrderInstanceVO>
     * @author zhouxinlei
     * @since 2026-01-28 15:35:15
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
     *
     * @param orderInstanceDto: 订单实例DTO对象
     * @author zhouxinlei
     * @since 2026-01-28 15:35:15
     */
    private void queryPageCheck(OrderInstanceDTO orderInstanceDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param orderInstanceDto: 订单实例DTO对象
     * @return OrderInstance
     * @author zhouxinlei
     * @since 2026-01-28 15:35:15
     */
    private OrderInstance convertPageQueryOrderInstance(OrderInstanceDTO orderInstanceDto) {
        return OrderInstanceConvert.INSTANCE.convertOrderInstance(orderInstanceDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param orderInstance: 订单实例
     * @param queryWrapper:  查询Wrapper
     * @author zhouxinlei
     * @since 2026-01-28 15:35:15
     */
    private void buildPageQueryWrapper(OrderInstance orderInstance, QueryWrapper<OrderInstance> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param orderInstanceVOPage: 分页显示VO
     * @return Page<OrderInstance>
     * @author zhouxinlei
     * @since 2026-01-28 15:35:15
     */
    private Page<OrderInstanceVO> assignment(Page<OrderInstanceVO> orderInstanceVOPage) {
        orderInstanceVOPage.getRecords().forEach(orderInstanceVO -> {
        });
        return orderInstanceVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<OrderInstance>
     * @author zhouxinlei
     * @since 2026-01-28 15:35:15
     */
    private Page<OrderInstanceVO> convertOrderInstanceVoPage(Page<OrderInstance> page) {
        return OrderInstanceConvert.INSTANCE.convertOrderInstanceVoPage(page);
    }

    @Override
    public OrderInstanceVO getById(Long id) {
        OrderInstance orderInstance = orderInstanceRepository.getById(id);
        return OrderInstanceConvert.INSTANCE.convertOrderInstanceVo(orderInstance);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        orderInstanceTaskRepository.deleteByOrderInstanceId(id);
        return orderInstanceRepository.deleteOrderInstance(id);
    }

    /**
     * Excel导出
     *
     * @param orderInstanceDto 订单实例导出DTO
     * @param response         http response
     * @author zhouxinlei
     * @since 2026-01-28 15:35:15
     */
    @Override
    public void exportData(OrderInstanceDTO orderInstanceDto, HttpServletResponse response) {

    }
}

