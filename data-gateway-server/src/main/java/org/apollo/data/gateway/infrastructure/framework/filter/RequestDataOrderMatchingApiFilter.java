package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.Assert;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.repository.order.OrderModelMatchRepository;
import org.apollo.data.gateway.infrastructure.entity.order.OrderData;
import org.apollo.data.gateway.infrastructure.entity.order.OrderModelMatch;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.Request;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.service.OrderMatchingService;
import org.apollo.data.gateway.infrastructure.framework.utils.RequestBodyDataUtils;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.Objects;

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
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return ApiFilterExecutionSupport.runBlocking(() -> {
            OrderData orderData = tryMatchOrder(exchange);
            if (orderData != null) {
                exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_ORDER_DATA, orderData);
            }
        }).then(Mono.defer(() -> chain.filter(exchange)));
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
        Assert.notNull(request,"Request Data为空");
        RequestBodyData processedBodyData = Objects.requireNonNull(request).getBody();

        String orderField = orderModelMatch.getOrderField();
        String orderFieldName = orderModelMatch.getOrderFieldName();
        String orderNo = null;
        String orderName = null;

        Map<String, Object> dataMap = RequestBodyDataUtils.convertBodyToMap(processedBodyData);
        if (!dataMap.isEmpty()) {
            orderNo = Convert.toStr(dataMap.get(orderField));
            orderName = Convert.toStr(dataMap.get(orderFieldName));
        }

        if (StringUtils.isEmpty(orderNo)) {
            return null;
        }

        log.info("匹配到订单号：[{}]", orderNo);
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
