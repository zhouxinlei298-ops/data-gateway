package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.convert.Convert;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.repository.order.OrderModelMatchRepository;
import org.apollo.data.gateway.infrastructure.entity.order.OrderData;
import org.apollo.data.gateway.infrastructure.entity.order.OrderModelMatch;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.Request;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.service.OrderMatchingService;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import com.github.sparkzxl.core.json.JsonUtils;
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
    private OrderMatchingService orderMatchingService;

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

        return orderMatchingService.getOrCreateOrderInstance(orderInfo.orderNo, orderInfo.orderName, taskCode);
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
