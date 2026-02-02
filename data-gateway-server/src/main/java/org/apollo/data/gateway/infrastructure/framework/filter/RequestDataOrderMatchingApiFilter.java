package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.Opt;
import cn.hutool.core.util.IdUtil;
import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.repository.order.*;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.order.*;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.Request;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

/**
 * description: 请求订单匹配过滤器
 * <p>
 * 责任：请求匹配订单并处理订单实例
 * <p>
 * 主要功能：
 * <ul>
 *   <li>根据订单模型匹配配置从请求体中提取订单号</li>
 *   <li>查询或创建订单实例</li>
 *   <li>管理订单实例任务列表</li>
 *   <li>设置当前正在执行的任务</li>
 * </ul>
 *
 * @author zhouxinlei
 * @since 2025-01-31
 */
@Slf4j
@Component
public class RequestDataOrderMatchingApiFilter implements ApiFilter, Ordered {

    @Autowired
    private OrderModelMatchRepository orderModelMatchRepository;
    @Autowired
    private OrderInstanceRepository orderInstanceRepository;
    @Autowired
    private OrderInstanceTaskRepository orderInstanceTaskRepository;
    @Autowired
    private OrderWorkflowRepository orderWorkflowRepository;
    @Autowired
    private OrderWorkflowTaskRepository orderWorkflowTaskRepository;

    @Override
    public Object filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        // 尝试匹配订单并处理
        OrderData orderData = tryMatchOrder(exchange);
        if (orderData == null) {
            return chain.filter(exchange);
        }

        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_ORDER_DATA, orderData);
        return chain.filter(exchange);
    }

    /**
     * 尝试匹配订单并处理
     *
     * @param exchange 请求上下文
     * @return 订单数据，不匹配则返回null
     */
    private OrderData tryMatchOrder(ServerApiDataExchange exchange) {
        RequestDataParam requestDataParam = exchange.getRequestDataParam();
        String taskCode = requestDataParam.getCode();

        // 查询订单模型匹配配置
        OrderModelMatch orderModelMatch = orderModelMatchRepository.getByModelCode(taskCode);
        if (orderModelMatch == null) {
            return null;
        }

        // 从请求体中提取订单号和订单名
        OrderInfo orderInfo = extractOrderInfo(exchange, orderModelMatch);
        if (orderInfo == null) {
            return null;
        }

        // 查询或创建订单实例
        return getOrCreateOrderInstance(orderInfo, taskCode);
    }

    /**
     * 从请求体中提取订单号和订单名
     *
     * @param exchange        请求上下文
     * @param orderModelMatch 订单模型匹配配置
     * @return 订单信息，提取失败返回null
     */
    private OrderInfo extractOrderInfo(ServerApiDataExchange exchange, OrderModelMatch orderModelMatch) {
        Request request = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        RequestBodyData processedBodyData = request.getBody();

        String orderField = orderModelMatch.getOrderField();
        String orderFieldName = orderModelMatch.getOrderFieldName();
        String orderNo = null;
        String orderName = null;

        Object body = processedBodyData.getBody();
        SchemaFieldTypeEnum bodyType = processedBodyData.getBodyType();

        if (bodyType.equals(SchemaFieldTypeEnum.JSON) || bodyType.equals(SchemaFieldTypeEnum.OBJECT)) {
            Map<String, Object> dataMap = JsonUtils.getJson().toMap(body);
            orderNo = Convert.toStr(dataMap.get(orderField));
            orderName = Convert.toStr(dataMap.get(orderFieldName));
        } else if (bodyType.equals(SchemaFieldTypeEnum.JSON_ARRAY)) {
            List<Map<String, Object>> mapList = JsonUtils.getJson().toJavaList(JsonUtils.getJson().toJson(body), new cn.hutool.core.lang.TypeReference<Map<String, Object>>() {
                @Override
                public Type getType() {
                    return super.getType();
                }
            });
            if (CollectionUtils.isNotEmpty(mapList)) {
                Map<String, Object> dataMap = mapList.get(0);
                orderNo = Convert.toStr(dataMap.get(orderField));
                orderName = Convert.toStr(dataMap.get(orderFieldName));
            }
        }

        log.info("匹配到订单号：[{}]", orderNo);
        if (StringUtils.isEmpty(orderNo)) {
            return null;
        }

        return new OrderInfo(orderNo, orderName);
    }

    /**
     * 查询或创建订单实例
     *
     * @param orderInfo 订单信息
     * @param taskCode  任务编码
     * @return 订单数据
     */
    private OrderData getOrCreateOrderInstance(OrderInfo orderInfo, String taskCode) {
        OrderInstance orderInstance = orderInstanceRepository.getByOrderNo(orderInfo.orderNo);

        if (orderInstance == null) {
            // 创建新订单实例及任务列表
            return createNewOrderWithTasks(orderInfo, taskCode);
        } else {
            // 更新现有订单实例
            return updateExistingOrderInstance(orderInstance, taskCode);
        }
    }

    /**
     * 创建新订单实例及任务列表
     *
     * @param orderInfo 订单信息
     * @param taskCode  任务编码
     * @return 订单数据
     */
    private OrderData createNewOrderWithTasks(OrderInfo orderInfo, String taskCode) {
        // 查询订单工作流
        OrderWorkflow orderWorkflow = orderWorkflowRepository.getBySubjectModelCode(taskCode);
        if (ObjectUtils.isEmpty(orderWorkflow)) {
            return null;
        }
        Long orderInstanceId = IdUtil.getSnowflakeNextId();

        // 创建订单实例
        OrderInstance orderInstance = new OrderInstance();
        orderInstance.setId(orderInstanceId);
        orderInstance.setOrderNo(orderInfo.orderNo);
        orderInstance.setOrderName(orderInfo.orderName);
        orderInstance.setWorkflowDefinitionKey(orderWorkflow.getWorkflowDefinitionKey());
        orderInstance.setWorkflowName(orderWorkflow.getWorkflowName());

        // 构建订单实例任务列表
        List<OrderWorkflowTask> orderWorkflowTaskList = orderWorkflowTaskRepository.listByOrderWorkflowId(orderWorkflow.getId());
        List<OrderInstanceTask> orderInstanceTaskList = buildOrderInstanceTaskList(orderInstanceId, orderWorkflowTaskList, taskCode);

        // 查找当前任务
        OrderInstanceTask currentTask = findCurrentTask(orderInstanceId, orderWorkflowTaskList, taskCode);

        // 构建订单数据
        OrderData orderData = new OrderData();
        orderData.setOrderInstance(orderInstance);
        orderData.setTaskList(orderInstanceTaskList);
        orderData.setCurrentTask(currentTask);
        orderData.setSaveFlag(true);

        return orderData;
    }

    /**
     * 更新现有订单实例
     *
     * @param orderInstance 已存在的订单实例
     * @param taskCode      任务编码
     * @return 订单数据
     */
    private OrderData updateExistingOrderInstance(OrderInstance orderInstance, String taskCode) {
        OrderInstanceTask currentOrderInstanceTask = orderInstanceTaskRepository.getByTaskCode(orderInstance.getId(), taskCode);

        OrderData orderData = new OrderData();
        orderData.setOrderInstance(orderInstance);
        orderData.setCurrentTask(currentOrderInstanceTask);
        orderData.setSaveFlag(false);

        return orderData;
    }

    /**
     * 查找当前任务
     *
     * @param orderInstanceId       订单实例ID
     * @param orderWorkflowTaskList 订单工作流任务列表
     * @param taskCode              当前任务编码
     * @return 当前任务，如果未找到返回null
     */
    private OrderInstanceTask findCurrentTask(Long orderInstanceId,
                                              List<OrderWorkflowTask> orderWorkflowTaskList,
                                              String taskCode) {
        for (OrderWorkflowTask orderWorkflowTask : orderWorkflowTaskList) {
            if (taskCode.equals(orderWorkflowTask.getTaskCode())) {
                OrderInstanceTask currentTask = new OrderInstanceTask();
                currentTask.setId(IdUtil.getSnowflakeNextId());
                currentTask.setOrderInstanceId(orderInstanceId);
                currentTask.setTaskType(orderWorkflowTask.getTaskType());
                currentTask.setTaskCode(orderWorkflowTask.getTaskCode());
                currentTask.setTaskName(orderWorkflowTask.getTaskName());
                currentTask.setSort(orderWorkflowTask.getSort());
                currentTask.setTaskStatus(TaskStatusEnum.HANDING.getCode());
                return currentTask;
            }
        }
        return null;
    }

    /**
     * 构建订单实例任务列表
     *
     * @param orderInstanceId       订单实例ID
     * @param orderWorkflowTaskList 订单工作流任务列表
     * @param currentTaskCode       当前任务编码
     * @return 订单实例任务列表（不包含当前任务）
     */
    private List<OrderInstanceTask> buildOrderInstanceTaskList(Long orderInstanceId,
                                                               List<OrderWorkflowTask> orderWorkflowTaskList,
                                                               String currentTaskCode) {
        List<OrderInstanceTask> orderInstanceTaskList = Lists.newArrayList();

        for (OrderWorkflowTask orderWorkflowTask : orderWorkflowTaskList) {
            // 提前判断：如果是当前任务，直接跳过（不需要加入待处理列表）
            if (currentTaskCode.equals(orderWorkflowTask.getTaskCode())) {
                continue;
            }

            // 只处理非当前任务
            OrderInstanceTask orderInstanceTask = new OrderInstanceTask();
            orderInstanceTask.setId(IdUtil.getSnowflakeNextId());
            orderInstanceTask.setOrderInstanceId(orderInstanceId);
            orderInstanceTask.setTaskType(orderWorkflowTask.getTaskType());
            orderInstanceTask.setTaskCode(orderWorkflowTask.getTaskCode());
            orderInstanceTask.setTaskName(orderWorkflowTask.getTaskName());
            orderInstanceTask.setSort(orderWorkflowTask.getSort());
            orderInstanceTask.setTaskStatus(TaskStatusEnum.IN_HAND.getCode());
            orderInstanceTaskList.add(orderInstanceTask);
        }

        return orderInstanceTaskList;
    }

    @Override
    public int getOrder() {
        return SortedApiEnum.REQUEST_DATA_ORDER_MATCHING_FILTER.getOrder();
    }

    /**
     * 订单信息内部类
     */
    private static class OrderInfo {
        final String orderNo;
        final String orderName;

        OrderInfo(String orderNo, String orderName) {
            this.orderNo = orderNo;
            this.orderName = orderName;
        }
    }
}
