package org.apollo.data.gateway.infrastructure.framework.filter;

import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.domain.repository.system.IpAccessRuleRepository;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.utils.ServerRequestUtils;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.utils.IpCidrValidator;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * IP访问校验过滤器
 * <p>
 * 职责：校验客户端IP是否在允许的访问规则内，最先执行
 *
 * @author zhouxinlei
 * @since 2026-05-10
 */
@Slf4j
@Component
public class IpAccessValidationApiFilter implements ApiFilter, Ordered {

    @Autowired
    private IpAccessRuleRepository ipAccessRuleRepository;

    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return ApiFilterExecutionSupport.runBlocking(() -> {
            RequestDataParam requestDataParam = exchange.getRequestDataParam();
            String appId = requestDataParam.getAppId();

            List<IpAccessRule> ipAccessRules = ipAccessRuleRepository.listByAppId(appId);
            String clientIp = ServerRequestUtils.getClientIp(exchange.getRequest());
            ArgumentAssert.isTrue(IpCidrValidator.validateIpAccess(clientIp, ipAccessRules),
                    "抱歉，当前服务需要特定权限才能访问，请联系管理员");

        }).then(Mono.defer(() -> chain.filter(exchange)));
    }

    @Override
    public int getOrder() {
        return SortedApiEnum.IP_ACCESS_VALIDATION_FILTER.getOrder();
    }
}
