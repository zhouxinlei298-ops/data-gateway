package org.apollo.data.gateway.infrastructure.framework.cache;

import cn.hutool.core.util.StrUtil;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.system.IpAccessRuleRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.apollo.gateway.common.entity.ApplicationData;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 数据面请求早期配置合并读组件（性能优化 T4，方案 4.2.2 读合并）。
 * <p>
 * 在链路第一个过滤器（{@code IpAccessValidationApiFilter}）一次性读取
 * {@code application_data}/{@code api}/{@code ip_access_rule} 三键，
 * 消除请求早期的串行 Redis 往返：
 * <ul>
 *   <li>第 1 次往返：multiGet({@code ip_access_rule}, {@code application_data})——两键均只含 appId，可同批构造；</li>
 *   <li>第 2 次往返：单读 {@code api} 键——该键含 tenantId，而 tenantId 只能从 application_data 读出
 *       （键依赖关系，无法与上两键同批；3 次串行往返因此收敛为 2 次）。</li>
 * </ul>
 * <p>
 * 一致性语义与现状完全相同：读取即 Redis 单点真相（命中短路值 = Redis 值）；
 * 未命中键在请求内按原仓储路径回源回填（loader 逻辑与回填 TTL 均不变）。
 * nonce 不参与任何合并（ADR-2）；映射类/加密配置不进本地缓存（零不一致约束）。
 * <p>
 * 开关 {@code data-gateway.performance.read-merge.enabled=false} 时过滤器跳过本组件，
 * 全部读取走原单键路径（现状行为）。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
@Component
public class RequestConfigPrefetcher {

    private final RedisTemplate<String, Object> redisTemplate;
    private final IpAccessRuleRepository ipAccessRuleRepository;
    private final ApplicationRepository applicationRepository;
    private final GatewayPerformanceProperties properties;

    public RequestConfigPrefetcher(RedisTemplate<String, Object> redisTemplate,
                                   IpAccessRuleRepository ipAccessRuleRepository,
                                   ApplicationRepository applicationRepository,
                                   GatewayPerformanceProperties properties) {
        this.redisTemplate = redisTemplate;
        this.ipAccessRuleRepository = ipAccessRuleRepository;
        this.applicationRepository = applicationRepository;
        this.properties = properties;
    }

    /**
     * 请求早期合并读取三键并填充预取容器。
     *
     * @param appId     应用 ID
     * @param modelCode 模型编码（API code）
     * @return 预取容器；调用方以 resolved 标记判断消费
     */
    public PrefetchedRequestConfig prefetch(String appId, String modelCode) {
        PrefetchedRequestConfig config = new PrefetchedRequestConfig();
        if (!properties.getReadMerge().isEnabled() || appId == null) {
            return config;
        }
        String ipKey = StrUtil.format(CacheKeyDefinition.IP_ACCESS_RULE, appId);
        String applicationDataKey = StrUtil.format(CacheKeyDefinition.APPLICATION_DATA, appId);
        // 第 1 次往返：两键合并读取（与 CacheService 同一 redisTemplate，序列化语义一致）
        List<Object> batched = redisTemplate.opsForValue().multiGet(List.of(ipKey, applicationDataKey));
        resolveIpAccessRules(appId, batched == null ? null : batched.get(0), config);
        resolveApplicationData(appId, batched == null ? null : batched.get(1), config);
        // 第 2 次往返：api 键依赖 tenantId（来自 application_data），单独读取
        resolveApi(appId, modelCode, config);
        return config;
    }

    @SuppressWarnings("unchecked")
    private void resolveIpAccessRules(String appId, Object cached, PrefetchedRequestConfig config) {
        if (isUsableList(cached)) {
            config.setIpResolved(true);
            config.setIpAccessRules((List<IpAccessRule>) cached);
            return;
        }
        // miss：走仓储原路径（cacheService.get 回源并回填，键不含 tenantId，本阶段上下文无关）
        config.setIpResolved(true);
        config.setIpAccessRules(ipAccessRuleRepository.listByAppId(appId));
    }

    private void resolveApplicationData(String appId, Object cached, PrefetchedRequestConfig config) {
        if (cached instanceof ApplicationData applicationData) {
            config.setApplicationResolved(true);
            config.setApplicationData(applicationData);
            return;
        }
        // miss：走仓储原路径（键不含 tenantId，本阶段上下文无关）
        config.setApplicationResolved(true);
        config.setApplicationData(applicationRepository.getApplicationDataByAppId(appId));
    }

    private void resolveApi(String appId, String modelCode, PrefetchedRequestConfig config) {
        ApplicationData applicationData = config.getApplicationData();
        if (applicationData == null || modelCode == null) {
            // 应用缺失时后续过滤器按现状失败；API 不预读
            return;
        }
        // 与 ApiRepositoryImpl 同构构造 api 键（tenantId 显式取自 application_data，不依赖线程上下文）
        String apiCacheId = StrUtil.format(CacheKeyDefinition.API,
                applicationData.getTenantId(), appId, modelCode);
        Object cached = redisTemplate.opsForValue().get(apiCacheId);
        if (cached instanceof Api api) {
            config.setApiResolved(true);
            config.setApi(api);
        }
        // miss：apiResolved=false，由第二个过滤器在租户上下文就绪后走仓储原路径回源
    }

    /** 防御性类型检查：历史脏数据（类型不符）视为 miss，回退仓储原路径（现状行为）。 */
    private boolean isUsableList(Object cached) {
        return cached instanceof List<?> list
                && (list.isEmpty() || list.get(0) instanceof IpAccessRule);
    }
}
