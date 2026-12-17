package org.apollo.data.gateway.infrastructure.framework.cache;

import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.system.IpAccessRuleRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import org.apollo.gateway.common.entity.ApplicationData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 请求早期三键合并读组件测试（性能优化 T4）。
 * <p>
 * 验收项：三键一次往返（multiGet 命中短路）；api 键因 tenantId 依赖单独一次读取；
 * miss 键回退仓储原路径（行为同现状）；开关关闭时零 Redis 调用。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
class RequestConfigPrefetcherTest {

    private static final String IP_KEY = "data-gateway:ip_access_rule:app-1";
    private static final String APP_DATA_KEY = "data-gateway:application_data:app-1";
    private static final String API_KEY = "data-gateway:api:tenant-1:app-1:code-1";

    private RedisTemplate<String, Object> redisTemplate;
    private ValueOperations<String, Object> valueOperations;
    private IpAccessRuleRepository ipAccessRuleRepository;
    private ApplicationRepository applicationRepository;
    private ApiRepository apiRepository;
    private RequestConfigPrefetcher prefetcher;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(RedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        ipAccessRuleRepository = mock(IpAccessRuleRepository.class);
        applicationRepository = mock(ApplicationRepository.class);
        apiRepository = mock(ApiRepository.class);

        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        prefetcher = new RequestConfigPrefetcher(
                redisTemplate, ipAccessRuleRepository, applicationRepository, properties);
    }

    private ApplicationData applicationData() {
        ApplicationData applicationData = new ApplicationData();
        applicationData.setAppId("app-1");
        applicationData.setTenantId("tenant-1");
        return applicationData;
    }

    @Test
    void mergedReadResolvesAllThreeKeysWithTwoRoundTripsAndSkipsRepositoriesOnHit() {
        ApplicationData applicationData = applicationData();
        List<IpAccessRule> rules = List.of(new IpAccessRule());
        Api api = new Api();
        when(valueOperations.multiGet(anyList())).thenReturn(List.of(rules, applicationData));
        when(valueOperations.get(API_KEY)).thenReturn(api);

        PrefetchedRequestConfig config = prefetcher.prefetch("app-1", "code-1");

        // 第 1 次往返：multiGet；第 2 次往返：api 单读；三键命中，仓储零调用
        verify(valueOperations).multiGet(List.of(IP_KEY, APP_DATA_KEY));
        verify(valueOperations).get(API_KEY);
        verify(ipAccessRuleRepository, never()).listByAppId(anyString());
        verify(applicationRepository, never()).getApplicationDataByAppId(anyString());
        assertThat(config.isIpResolved()).isTrue();
        assertThat(config.getIpAccessRules()).isSameAs(rules);
        assertThat(config.isApplicationResolved()).isTrue();
        assertThat(config.getApplicationData()).isSameAs(applicationData);
        assertThat(config.isApiResolved()).isTrue();
        assertThat(config.getApi()).isSameAs(api);
    }

    @Test
    void ipAndApplicationMissFallBackToRepositoryOriginalPath() {
        when(valueOperations.multiGet(anyList())).thenReturn(java.util.Arrays.asList(null, null));
        when(ipAccessRuleRepository.listByAppId("app-1")).thenReturn(List.of());
        when(applicationRepository.getApplicationDataByAppId("app-1")).thenReturn(applicationData());
        // application_data 回源成功后 api 键被单读，miss 时 apiResolved=false 交由过滤器原路径回源
        when(valueOperations.get(API_KEY)).thenReturn(null);

        PrefetchedRequestConfig config = prefetcher.prefetch("app-1", "code-1");

        verify(ipAccessRuleRepository).listByAppId("app-1");
        verify(applicationRepository).getApplicationDataByAppId("app-1");
        assertThat(config.isIpResolved()).isTrue();
        assertThat(config.getIpAccessRules()).isEmpty();
        assertThat(config.isApplicationResolved()).isTrue();
        assertThat(config.isApiResolved()).isFalse();
    }

    @Test
    void applicationMissingSkipsApiKeyLookupAndLeavesApiUnresolved() {
        when(valueOperations.multiGet(anyList())).thenReturn(java.util.Arrays.asList(null, null));
        when(ipAccessRuleRepository.listByAppId("app-1")).thenReturn(List.of());
        when(applicationRepository.getApplicationDataByAppId("app-1")).thenReturn(null);

        PrefetchedRequestConfig config = prefetcher.prefetch("app-1", "code-1");

        verify(valueOperations, never()).get(anyString());
        assertThat(config.isApplicationResolved()).isTrue();
        assertThat(config.getApplicationData()).isNull();
        assertThat(config.isApiResolved()).isFalse();
    }

    @Test
    void typeMismatchedCacheEntryIsTreatedAsMissToPreserveCurrentBehavior() {
        when(valueOperations.multiGet(anyList())).thenReturn(java.util.Arrays.asList("dirty-ip", "dirty-app"));
        when(ipAccessRuleRepository.listByAppId("app-1")).thenReturn(List.of());
        when(applicationRepository.getApplicationDataByAppId("app-1")).thenReturn(applicationData());
        when(valueOperations.get(API_KEY)).thenReturn("dirty-api");

        PrefetchedRequestConfig config = prefetcher.prefetch("app-1", "code-1");

        // 历史脏数据按 miss 处理，回退仓储原路径（现状行为），不做强转
        verify(ipAccessRuleRepository).listByAppId("app-1");
        verify(applicationRepository).getApplicationDataByAppId("app-1");
        assertThat(config.isIpResolved()).isTrue();
        assertThat(config.getIpAccessRules()).isEmpty();
        assertThat(config.isApiResolved()).isFalse();
    }

    @Test
    void disabledSwitchTouchesNoRedisAndNothingResolved() {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getReadMerge().setEnabled(false);
        RequestConfigPrefetcher disabled = new RequestConfigPrefetcher(
                redisTemplate, ipAccessRuleRepository, applicationRepository, properties);

        PrefetchedRequestConfig config = disabled.prefetch("app-1", "code-1");

        verify(valueOperations, never()).multiGet(anyList());
        verify(valueOperations, never()).get(anyString());
        verify(ipAccessRuleRepository, never()).listByAppId(anyString());
        verify(applicationRepository, never()).getApplicationDataByAppId(anyString());
        assertThat(config.isIpResolved()).isFalse();
        assertThat(config.isApplicationResolved()).isFalse();
        assertThat(config.isApiResolved()).isFalse();
    }
}
