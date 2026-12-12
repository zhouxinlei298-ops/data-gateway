package org.apollo.data.gateway.infrastructure.framework.filter;

import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.domain.repository.system.IpAccessRuleRepository;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import org.apollo.data.gateway.infrastructure.framework.cache.PrefetchedRequestConfig;
import org.apollo.data.gateway.infrastructure.framework.cache.RequestConfigPrefetcher;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.utils.ServerRequestUtils;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.utils.IpCidrValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * IP访问校验过滤器，链路中第一个执行的过滤器，负责验证客户端IP是否在允许的访问规则内。
 * <p>
 * 该过滤器从 {@link ServerApiDataExchange} 中获取请求参数和应用ID，
 * 通过 {@link IpAccessRuleRepository} 查询该应用配置的IP访问规则列表，
 * 然后使用 {@link IpCidrValidator} 校验客户端IP是否匹配允许的IP或CIDR范围。
 * 若校验不通过，则抛出参数异常以中断请求链路。
 * <p>
 * 由于IP规则查询和校验为同步操作，本过滤器通过 {@link ApiFilterExecutionSupport#runBlocking}
 * 切换到 {@code boundedElastic} 线程池执行，避免阻塞Reactor事件循环。
 *
 * @author zhouxinlei
 * @see IpAccessRuleRepository
 * @see IpCidrValidator
 * @see org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum#IP_ACCESS_VALIDATION_FILTER
 * @since 2026-05-10
 */
@Slf4j
@Component
public class IpAccessValidationApiFilter implements ApiFilter, Ordered {

    @Autowired
    private IpAccessRuleRepository ipAccessRuleRepository;

    @Autowired
    private RequestConfigPrefetcher requestConfigPrefetcher;

    /**
     * 执行IP访问校验逻辑：查询应用的IP访问规则并验证客户端IP是否在允许范围内。
     * <p>
     * 校验通过后通过 {@code chain.filter(exchange)} 继续执行后续过滤器；
     * 校验失败则抛出 {@code ArgumentException} 中断链路。
     *
     * @param exchange 服务端API数据交换对象，包含请求参数和客户端请求信息
     * @param chain    过滤器链，用于将请求传递给下一个过滤器
     * @return {@code Mono<Object>} 校验通过后继续链路执行的结果
     */
    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return ApiFilterExecutionSupport.runBlocking(() -> {
            RequestDataParam requestDataParam = exchange.getRequestDataParam();
            String appId = requestDataParam.getAppId();

            // 性能优化 T4：请求早期合并读取 application_data/api/ip_access_rule 三键（3→2 次往返），
            // 容器放入 exchange attributes 供后续过滤器消费；开关关闭时容器内 resolved 标记全 false，行为同现状
            PrefetchedRequestConfig prefetched = requestConfigPrefetcher.prefetch(appId, requestDataParam.getCode());
            exchange.getAttributes().put(GatewayConstant.GATEWAY_REQUEST_CONFIG_PREFETCH, prefetched);

            List<IpAccessRule> ipAccessRules = prefetched.isIpResolved()
                    ? prefetched.getIpAccessRules()
                    : ipAccessRuleRepository.listByAppId(appId);
            String clientIp = ServerRequestUtils.getClientIp(exchange.getRequest());
            ArgumentAssert.isTrue(IpCidrValidator.validateIpAccess(clientIp, ipAccessRules),
                    "抱歉，当前服务需要特定权限才能访问，请联系管理员");

        }).then(Mono.defer(() -> chain.filter(exchange)));
    }

    /**
     * 获取过滤器的执行顺序值。
     * <p>
     * 返回 {@link SortedApiEnum#IP_ACCESS_VALIDATION_FILTER} 对应的顺序值，
     * 确保本过滤器在链路中最先执行。
     *
     * @return 过滤器执行顺序值
     */
    @Override
    public int getOrder() {
        return SortedApiEnum.IP_ACCESS_VALIDATION_FILTER.getOrder();
    }
}
