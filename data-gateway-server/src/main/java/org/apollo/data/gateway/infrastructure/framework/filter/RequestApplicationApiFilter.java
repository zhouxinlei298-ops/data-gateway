package org.apollo.data.gateway.infrastructure.framework.filter;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.framework.cache.PrefetchedRequestConfig;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.context.ReactorRequestContextHolder;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.ApplicationData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * 请求应用过滤器，链路中第二个执行的过滤器，负责获取并验证应用信息和API接口信息。
 * <p>
 * 该过滤器从请求参数中提取 {@code appId} 和 {@code code}（模型编码），
 * 分别通过 {@link ApplicationRepository} 和 {@link ApiRepository} 查询应用数据和API接口配置，
 * 校验应用是否存在、API接口是否启用。校验通过后，将应用和API信息封装为
 * {@link ApplicationAPIData} 并存入 {@link ServerApiDataExchange} 属性上下文，
 * 供后续过滤器（解密、映射等）使用。
 * <p>
 * 同时将租户ID设置到 {@link com.github.sparkzxl.core.context.RequestLocalContextHolder}，
 * 并通过 Reactor Context 传递到后续的响应式链路中，确保多租户隔离。
 * <p>
 * 由于应用和API查询涉及同步数据库操作，本过滤器通过 {@link ApiFilterExecutionSupport#callBlocking}
 * 切换到 {@code boundedElastic} 线程池执行。
 *
 * @author zhouxinlei
 * @see ApplicationRepository
 * @see ApiRepository
 * @see ApplicationAPIData
 * @see org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum#REQUEST_APPLICATION_FILTER
 * @since 2025-06-10 16:46:18
 */
@Component
public class RequestApplicationApiFilter implements ApiFilter, Ordered {

    @Autowired
    private ApplicationRepository applicationRepository;
    @Autowired
    private ApiRepository apiRepository;

    /**
     * 执行请求应用校验逻辑：验证应用ID和模型编码，查询并校验应用信息与接口配置，
     * 将结果存入交换上下文后继续执行后续过滤器。
     * <p>
     * 校验失败时抛出 {@code ArgumentException} 中断链路；成功后将租户上下文通过
     * Reactor Context 传播到后续过滤器。
     *
     * @param exchange 服务端API数据交换对象，包含请求参数和属性上下文
     * @param chain    过滤器链，用于将请求传递给下一个过滤器
     * @return {@code Mono<Object>} 校验通过后继续链路执行的结果
     */
    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return ApiFilterExecutionSupport.callBlocking(() -> {
            // 获取并验证应用ID
            RequestDataParam requestDataParam = exchange.getRequestDataParam();
            ArgumentAssert.notNull(requestDataParam, "请求参数不能为空");

            String appId = requestDataParam.getAppId();
            ArgumentAssert.notEmpty(appId, "应用ID不存在");

            // 性能优化 T4：优先消费请求早期合并读容器（IpAccessValidationApiFilter 填充），
            // resolved=false 时回退原单键路径，行为同现状
            Object prefetchedAttribute =
                    exchange.getAttributes().get(GatewayConstant.GATEWAY_REQUEST_CONFIG_PREFETCH);
            PrefetchedRequestConfig prefetched = prefetchedAttribute instanceof PrefetchedRequestConfig config
                    ? config : null;

            // 获取并验证应用信息
            ApplicationData applicationData = prefetched != null && prefetched.isApplicationResolved()
                    ? prefetched.getApplicationData()
                    : applicationRepository.getApplicationDataByAppId(appId);
            ArgumentAssert.notNull(applicationData, "应用信息不存在，appId: {}", appId);
            RequestLocalContextHolder.setTenantId(applicationData.getTenantId());

            // 获取并验证接口信息
            String modelCode = requestDataParam.getCode();
            ArgumentAssert.notEmpty(modelCode, "模型编码不存在");

            Api api = prefetched != null && prefetched.isApiResolved()
                    ? prefetched.getApi()
                    : apiRepository.getApiByModelCode(appId, modelCode);
            ArgumentAssert.notNull(api, "API接口信息不存在，appId: {}, code: {}", appId, modelCode);
            ArgumentAssert.isTrue(ApiRoleEnum.SOURCE.getCode().equals(api.getApiRole()), "该API不能作为开放网关入站源接口");
            ArgumentAssert.isTrue(api.getStatus(), "抱歉，该功能暂时还不能使用。请联系管理员了解详情，谢谢！");
            // 构建并存储应用API数据
            ApplicationAPIData applicationApiData = new ApplicationAPIData();
            applicationApiData.setApplicationData(applicationData);
            applicationApiData.setApi(api);

            exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA, applicationApiData);

            return RequestLocalContextHolder.getLocalMap();
        }).flatMap(localMap -> chain.filter(exchange)
                .contextWrite(context -> ReactorRequestContextHolder.withContextMap(context, localMap)));
    }

    /**
     * 获取过滤器的执行顺序值。
     * <p>
     * 返回 {@link SortedApiEnum#REQUEST_APPLICATION_FILTER} 对应的顺序值，
     * 确保本过滤器在IP校验之后执行。
     *
     * @return 过滤器执行顺序值
     */
    @Override
    public int getOrder() {
        return SortedApiEnum.REQUEST_APPLICATION_FILTER.getOrder();
    }
}
