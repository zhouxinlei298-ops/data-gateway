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
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDocument;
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
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

/**
 * 请求订单匹配过滤器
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
        OrderData orderData = tryMatchOrder(exchange);
        if (orderData == null) {
            return chain.filter(exchange);
        }

        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_ORDER_DATA, orderData);
        return chain.filter(exchange);
    }

    private OrderData tryMatchOrder(ServerApiDataExchange exchange) {
        RequestDataParam requestDataParam = exchange.getRequestDataParam();
        String taskCode = requestDataParam.getCode();

        OrderModelMatch orderModelMatch = orderModelMatchRepository.getByModelCode(taskCode);
        if (orderModelMatch == null) {
            return null;
        }

        OrderInfo orderInfo = extractOrderInfo(exchange, orderModelMatch);
        if (orderInfo == null) {
            return null;
        }

        return getOrCreateOrderInstance(orderInfo, taskCode);
    }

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

    private OrderData getOrCreateOrderInstance(OrderInfo orderInfo, String taskCode) {
        OrderInstanceDocument orderInstance = orderInstanceRepository.getByOrderNo(orderInfo.orderNo);

        if (orderInstance == null) {
            return createNewOrderWithTasks(orderInfo, taskCode);
        } else {
            return updateExistingOrderInstance(orderInstance, taskCode);
        }
    }

    private OrderData createNewOrderWithTasks(OrderInfo orderInfo, String taskCode) {
        OrderWorkflow orderWorkflow = orderWorkflowRepository.getBySubjectModelCode(taskCode);
        if (ObjectUtils.isEmpty(orderWorkflow)) {
            return null;
        }
        Long orderInstanceId = IdUtil.getSnowflakeNextId();
        String tenantId = RequestLocalContextHolder.getTenantId();

        OrderInstanceDocument orderInstance = new OrderInstanceDocument();
        orderInstance.setId(orderInstanceId);
        orderInstance.setTenantId(tenantId);
        orderInstance.setOrderNo(orderInfo.orderNo);
        orderInstance.setOrderName(orderInfo.orderName);
        orderInstance.setWorkflowDefinitionKey(orderWorkflow.getWorkflowDefinitionKey());
        orderInstance.setWorkflowName(orderWorkflow.getWorkflowName());

        List<OrderWorkflowTask> orderWorkflowTaskList = orderWorkflowTaskRepository.listByOrderWorkflowId(orderWorkflow.getId());
        List<OrderInstanceTaskDocument> orderInstanceTaskList = buildOrderInstanceTaskList(orderInstanceId, tenantId, orderWorkflowTaskList, taskCode);
        OrderInstanceTaskDocument currentTask = findCurrentTask(orderInstanceId, tenantId, orderWorkflowTaskList, taskCode);

        OrderData orderData = new OrderData();
        orderData.setOrderInstance(orderInstance);
        orderData.setTaskList(orderInstanceTaskList);
        orderData.setCurrentTask(currentTask);
        orderData.setSaveFlag(true);

        return orderData;
    }

    private OrderData updateExistingOrderInstance(OrderInstanceDocument orderInstance, String taskCode) {
        OrderInstanceTaskDocument currentOrderInstanceTask = orderInstanceTaskRepository.getByTaskCode(orderInstance.getId(), taskCode);

        OrderData orderData = new OrderData();
        orderData.setOrderInstance(orderInstance);
        orderData.setCurrentTask(currentOrderInstanceTask);
        orderData.setSaveFlag(false);

        return orderData;
    }

    private OrderInstanceTaskDocument findCurrentTask(Long orderInstanceId,
                                                      String tenantId,
                                                      List<OrderWorkflowTask> orderWorkflowTaskList,
                                                      String taskCode) {
        for (OrderWorkflowTask orderWorkflowTask : orderWorkflowTaskList) {
            if (taskCode.equals(orderWorkflowTask.getTaskCode())) {
                OrderInstanceTaskDocument currentTask = new OrderInstanceTaskDocument();
                currentTask.setId(IdUtil.getSnowflakeNextId());
                currentTask.setTenantId(tenantId);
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

    private List<OrderInstanceTaskDocument> buildOrderInstanceTaskList(Long orderInstanceId,
                                                                       String tenantId,
                                                                       List<OrderWorkflowTask> orderWorkflowTaskList,
                                                                       String currentTaskCode) {
        List<OrderInstanceTaskDocument> orderInstanceTaskList = Lists.newArrayList();

        for (OrderWorkflowTask orderWorkflowTask : orderWorkflowTaskList) {
            if (currentTaskCode.equals(orderWorkflowTask.getTaskCode())) {
                continue;
            }

            OrderInstanceTaskDocument orderInstanceTask = new OrderInstanceTaskDocument();
            orderInstanceTask.setId(IdUtil.getSnowflakeNextId());
            orderInstanceTask.setTenantId(tenantId);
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

    private static class OrderInfo {
        final String orderNo;
        final String orderName;

        OrderInfo(String orderNo, String orderName) {
            this.orderNo = orderNo;
            this.orderName = orderName;
        }
    }
}
