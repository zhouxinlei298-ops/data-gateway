package org.apollo.data.gateway.domain.service.order;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.common.collect.Lists;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskDataRepository;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTask;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskRepository;
import org.apollo.data.gateway.application.service.order.OrderInstanceTaskService;
import org.apollo.data.gateway.domain.convert.OrderInstanceTaskConvert;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDTO;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTaskData;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 订单实例任务 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderInstanceTaskServiceImpl implements OrderInstanceTaskService {

    private final OrderInstanceTaskRepository orderInstanceTaskRepository;
    private final OrderInstanceTaskDataRepository orderInstanceTaskDataRepository;

    @Override
    public List<OrderInstanceTaskVO> list(OrderInstanceTaskDTO orderInstanceTaskDto) {
        queryListCheck(orderInstanceTaskDto);
        OrderInstanceTask orderInstanceTask = convertOrderInstanceTaskListQuery(orderInstanceTaskDto);
        QueryWrapper<OrderInstanceTask> queryWrapper = new QueryWrapper<>(orderInstanceTask);
        buildListQueryWrapper(orderInstanceTask, queryWrapper);
        List<OrderInstanceTask> orderInstanceTaskList = orderInstanceTaskRepository.list(queryWrapper);
        List<OrderInstanceTaskVO> orderInstanceTaskVoList = convertOrderInstanceTaskVoList(orderInstanceTaskList);
        return assignment(orderInstanceTaskVoList);
    }

    /**
     * 集合条件检查
     *
     * @param orderInstanceTaskDto: 订单实例任务DTO对象
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private void queryListCheck(OrderInstanceTaskDTO orderInstanceTaskDto) {
        Long orderInstanceId = orderInstanceTaskDto.getOrderInstanceId();
        ArgumentAssert.notNull(orderInstanceId, "订单实例ID不能为空");
    }

    /**
     * 列表查询模型转换
     *
     * @param orderInstanceTaskDto: 订单实例任务DTO对象
     * @return Page<OrderInstanceTask>
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private OrderInstanceTask convertOrderInstanceTaskListQuery(OrderInstanceTaskDTO orderInstanceTaskDto) {
        return OrderInstanceTaskConvert.INSTANCE.convertOrderInstanceTask(orderInstanceTaskDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param orderInstanceTask: 订单实例任务
     * @param queryWrapper:      查询Wrapper
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private void buildListQueryWrapper(OrderInstanceTask orderInstanceTask, QueryWrapper<OrderInstanceTask> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param orderInstanceTaskList: 订单实例任务列表
     * @return List<OrderInstanceTaskVO>
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    public List<OrderInstanceTaskVO> convertOrderInstanceTaskVoList(List<OrderInstanceTask> orderInstanceTaskList) {
        return OrderInstanceTaskConvert.INSTANCE.convertOrderInstanceTaskVoList(orderInstanceTaskList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param orderInstanceTaskVoList: 订单实例任务VO列表
     * @return List<OrderInstanceTask>
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private List<OrderInstanceTaskVO> assignment(List<OrderInstanceTaskVO> orderInstanceTaskVoList) {
        if (CollectionUtils.isEmpty(orderInstanceTaskVoList)) {
            return orderInstanceTaskVoList;
        }
        List<Long> orderInstanceTaskIdList = orderInstanceTaskVoList.stream().map(OrderInstanceTaskVO::getId).collect(Collectors.toList());
        List<OrderInstanceTaskData> orderInstanceTaskDataList = orderInstanceTaskDataRepository.list(new LambdaQueryWrapper<OrderInstanceTaskData>()
                .select(OrderInstanceTaskData::getOrderInstanceTaskId,
                        OrderInstanceTaskData::getTaskInstanceId)
                .in(OrderInstanceTaskData::getOrderInstanceTaskId, orderInstanceTaskIdList));
        Map<Long, List<Long>> orderInstanceTaskDataMap = orderInstanceTaskDataList.stream().collect(Collectors.groupingBy(
                OrderInstanceTaskData::getOrderInstanceTaskId,
                Collectors.mapping(OrderInstanceTaskData::getTaskInstanceId, Collectors.toList())));
        orderInstanceTaskVoList.forEach(orderInstanceTaskVo ->
                orderInstanceTaskVo.setTaskInstanceIds(
                        orderInstanceTaskDataMap.getOrDefault(orderInstanceTaskVo.getId(), Lists.newArrayList())));
        return orderInstanceTaskVoList;
    }

}

