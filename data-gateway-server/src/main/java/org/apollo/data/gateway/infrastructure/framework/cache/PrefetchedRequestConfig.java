package org.apollo.data.gateway.infrastructure.framework.cache;

import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import org.apollo.gateway.common.entity.ApplicationData;

import java.util.List;

/**
 * 单次数据面请求的早期配置预取容器（性能优化 T4，方案 4.2.2）。
 * <p>
 * 请求早期（{@code IpAccessValidationApiFilter}）由
 * {@link RequestConfigPrefetcher} 一次性读取三键并填充本容器，
 * 后续过滤器从容器消费，不再逐键串行读 Redis。
 * <p>
 * 一致性语义：容器值来自 Redis 单点真相（multiGet/get），实例间一致性与现状完全相同；
 * 管理面删键后，下一个请求的预取即读到删除后的状态（零不一致约束保持）。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
public class PrefetchedRequestConfig {

    /** IP 访问规则：已解析（含回源）时为 true，消费方可直接使用 {@link #ipAccessRules}。 */
    private boolean ipResolved;
    private List<IpAccessRule> ipAccessRules;

    /** 应用数据：已解析（含回源）时为 true，消费方可直接使用 {@link #applicationData}。 */
    private boolean applicationResolved;
    private ApplicationData applicationData;

    /** API 配置：仅 Redis 命中时为 true（回源须待租户上下文就绪后由仓储原路径执行）。 */
    private boolean apiResolved;
    private Api api;

    public boolean isIpResolved() {
        return ipResolved;
    }

    public void setIpResolved(boolean ipResolved) {
        this.ipResolved = ipResolved;
    }

    public List<IpAccessRule> getIpAccessRules() {
        return ipAccessRules;
    }

    public void setIpAccessRules(List<IpAccessRule> ipAccessRules) {
        this.ipAccessRules = ipAccessRules;
    }

    public boolean isApplicationResolved() {
        return applicationResolved;
    }

    public void setApplicationResolved(boolean applicationResolved) {
        this.applicationResolved = applicationResolved;
    }

    public ApplicationData getApplicationData() {
        return applicationData;
    }

    public void setApplicationData(ApplicationData applicationData) {
        this.applicationData = applicationData;
    }

    public boolean isApiResolved() {
        return apiResolved;
    }

    public void setApiResolved(boolean apiResolved) {
        this.apiResolved = apiResolved;
    }

    public Api getApi() {
        return api;
    }

    public void setApi(Api api) {
        this.api = api;
    }
}
