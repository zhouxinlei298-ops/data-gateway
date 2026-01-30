package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.Opt;
import cn.hutool.core.lang.TypeReference;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskRepository;
import org.apollo.data.gateway.domain.repository.order.OrderWorkflowRepository;
import org.apollo.data.gateway.domain.repository.order.OrderWorkflowTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.order.*;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.Request;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.phoenix.core.support.ArgumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

/**
 * description: 应用请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Component
public class RequestDataMappingApiFilter implements ApiFilter, Ordered {

    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;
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
        // 获取并验证请求数据
        ApplicationAPIData applicationApiData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
        Request request = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        ArgumentAssert.notNull(request, "API请求体数据不能为空");

        // 获取请求体和Schema定义
        RequestBodyData requestBodyData = request.getBody();
        ArgumentAssert.notNull(requestBodyData, "请求体不能为空");

        String requestDataDefinition = Opt.ofNullable(applicationApiData)
                .map(ApplicationAPIData::getApi)
                .map(Api::getRequestDataDefinition)
                .orElse("");
        // 解析JSON并存储原始数据
        Map<String, Object> data = parseRequestBody(requestBodyData);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY, data);

        // 应用Schema验证和转换
        RequestBodyData processedBodyData = processRequestBody(requestDataDefinition, data);
        request.setBody(processedBodyData);

        // 更新请求数据并继续过滤器链
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, request);

        RequestDataParam requestDataParam = exchange.getRequestDataParam();
        String taskCode = requestDataParam.getCode();
        OrderWorkflow orderWorkflow = orderWorkflowRepository.getByTaskCode(taskCode);
        if (ObjectUtils.isEmpty(orderWorkflow)) {
            return chain.filter(exchange);
        }
        String orderField = orderWorkflow.getOrderField();
        String orderFieldName = orderWorkflow.getOrderFieldName();
        String orderNo = null;
        String orderName = null;
        Object body = processedBodyData.getBody();
        SchemaFieldTypeEnum bodyType = processedBodyData.getBodyType();
        if (bodyType.equals(SchemaFieldTypeEnum.JSON) || bodyType.equals(SchemaFieldTypeEnum.OBJECT)) {
            Map<String, Object> dataMap = JsonUtils.getJson().toMap(body);
            orderNo = Convert.toStr(dataMap.get(orderField));
            orderName = Convert.toStr(dataMap.get(orderFieldName));
        } else if (bodyType.equals(SchemaFieldTypeEnum.JSON_ARRAY)) {
            List<Map<String, Object>> mapList = JsonUtils.getJson().toJavaList(JsonUtils.getJson().toJson(body), new TypeReference<Map<String, Object>>() {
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
            return chain.filter(exchange);
        }
        OrderInstance orderInstance = orderInstanceRepository.getByOrderNo(orderWorkflow.getWorkflowDefinitionKey(), orderNo);
        OrderData orderData = new OrderData();
        OrderInstanceTask currentOrderInstanceTask = null;
        if (ObjectUtils.isEmpty(orderInstance)) {
            Long orderInstanceId = IdUtil.getSnowflakeNextId();
            orderInstance = new OrderInstance();
            orderInstance.setId(orderInstanceId);
            orderInstance.setOrderNo(orderNo);
            orderInstance.setOrderName(orderName);
            orderInstance.setWorkflowDefinitionKey(orderWorkflow.getWorkflowDefinitionKey());
            orderInstance.setWorkflowName(orderWorkflow.getWorkflowName());
            List<OrderWorkflowTask> orderWorkflowTaskList = orderWorkflowTaskRepository.listByOrderWorkflowId(orderWorkflow.getId());
            List<OrderInstanceTask> orderInstanceTaskList = Lists.newArrayList();
            for (OrderWorkflowTask orderWorkflowTask : orderWorkflowTaskList) {
                OrderInstanceTask orderInstanceTask = new OrderInstanceTask();
                orderInstanceTask.setId(IdUtil.getSnowflakeNextId());
                orderInstanceTask.setOrderInstanceId(orderInstanceId);
                orderInstanceTask.setTaskType(orderWorkflowTask.getTaskType());
                orderInstanceTask.setTaskCode(orderWorkflowTask.getTaskCode());
                orderInstanceTask.setTaskName(orderWorkflowTask.getTaskName());
                if (taskCode.equals(orderWorkflowTask.getTaskCode())) {
                    orderInstanceTask.setTaskStatus(TaskStatusEnum.HANDING.getCode());
                    currentOrderInstanceTask = orderInstanceTask;
                    continue;
                } else {
                    orderInstanceTask.setTaskStatus(TaskStatusEnum.IN_HAND.getCode());
                }
                orderInstanceTaskList.add(orderInstanceTask);
            }
            orderData.setTaskList(orderInstanceTaskList);
            orderData.setSaveFlag(true);
        } else {
            currentOrderInstanceTask = orderInstanceTaskRepository.getByTaskCode(orderInstance.getId(), taskCode);
            orderData.setSaveFlag(false);
        }
        orderData.setOrderInstance(orderInstance);
        orderData.setCurrentTask(currentOrderInstanceTask);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_ORDER_DATA, orderData);
        return chain.filter(exchange);
    }

    /**
     * 解析请求体JSON字符串为Map
     *
     * @param requestBodyData 请求Body数据
     * @return Map<String, Object>
     */
    private Map<String, Object> parseRequestBody(RequestBodyData requestBodyData) {
        try {
            return JsonUtils.getJson().toMap(requestBodyData.getBody(), Object.class);
        } catch (Exception e) {
            throw new ArgumentException("请求体JSON解析失败: " + e.getMessage(), e);
        }
    }

    /**
     * 处理请求体数据，应用Schema定义并验证
     *
     * @param requestDataDefinition Schema定义
     * @param data                  请求数据
     * @return RequestBodyData
     */
    private RequestBodyData processRequestBody(String requestDataDefinition, Map<String, Object> data) {
        RequestBodyData bodyData = dataSchemaDefinitionResolver.resolver2RequestData(requestDataDefinition, data);
        Object body = bodyData.getBody();
        ArgumentAssert.notNull(body, "处理后的请求体不能为空");
        return bodyData;
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 2;
    }
}
