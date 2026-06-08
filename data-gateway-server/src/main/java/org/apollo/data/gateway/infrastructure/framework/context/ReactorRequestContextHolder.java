package org.apollo.data.gateway.infrastructure.framework.context;

import com.github.sparkzxl.core.constant.BaseContextConstants;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import reactor.util.context.Context;
import reactor.util.context.ContextView;

import java.util.HashMap;
import java.util.Map;

/**
 * description: Reactor Context 与传统 ThreadLocal 请求上下文之间的桥接工具类。
 * <p>
 * 在响应式（Reactor）编程模型中，线程随时可能切换，ThreadLocal 无法自动传播。
 * 本工具类将 {@link RequestLocalContextHolder} 中的 ThreadLocal 数据写入 Reactor {@link Context}，
 * 使租户标识、用户信息等上下文数据能够在响应式链路中安全传递。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-22
 */
public final class ReactorRequestContextHolder {

    /**
     * Reactor Context 中存储本地上下文 Map 的键名
     */
    private static final String LOCAL_CONTEXT_KEY = ReactorRequestContextHolder.class.getName() + ".LOCAL_CONTEXT";

    private ReactorRequestContextHolder() {
    }

    /**
     * 从当前线程的 ThreadLocal 中读取请求上下文，并将其写入 Reactor Context。
     * <p>
     * 通常在响应式链路的起点调用，将 Servlet 线程中的上下文快照保存到 Reactor Context，
     * 以便后续在调度线程中也能访问到请求上下文信息。
     * </p>
     *
     * @param context 当前 Reactor 上下文
     * @return 包含 ThreadLocal 快照的新 Reactor 上下文
     */
    public static Context withThreadLocal(Context context) {
        return withContextMap(context, RequestLocalContextHolder.getLocalMap());
    }

    /**
     * 将给定的上下文 Map 写入 Reactor Context。
     * <p>
     * 会对传入的 Map 进行深拷贝后再存储，以避免后续修改影响已存储的快照。
     * </p>
     *
     * @param context  当前 Reactor 上下文
     * @param localMap 需要存入 Reactor Context 的上下文数据 Map
     * @return 包含上下文 Map 快照的新 Reactor 上下文
     */
    public static Context withContextMap(Context context, Map<String, Object> localMap) {
        return context.put(LOCAL_CONTEXT_KEY, copy(localMap));
    }

    /**
     * 在 Reactor Context 中设置租户标识（tenantId）。
     * <p>
     * 会先获取当前 Reactor Context 中已有的上下文 Map，向其中写入或更新 tenantId，
     * 然后重新存入 Reactor Context。
     * </p>
     *
     * @param context  当前 Reactor 上下文
     * @param tenantId 租户标识
     * @return 包含更新后租户标识的新 Reactor 上下文
     */
    public static Context withTenantId(Context context, String tenantId) {
        Map<String, Object> localMap = getContextMap(context);
        localMap.put(BaseContextConstants.TENANT_ID, tenantId);
        return withContextMap(context, localMap);
    }

    /**
     * 从 Reactor Context 中获取当前租户标识。
     *
     * @param contextView Reactor 上下文视图（只读）
     * @return 租户标识字符串，如果不存在则返回空字符串
     */
    public static String getTenantId(ContextView contextView) {
        Object tenantId = getContextMap(contextView).get(BaseContextConstants.TENANT_ID);
        return tenantId == null ? "" : String.valueOf(tenantId);
    }

    /**
     * 从 Reactor Context 中获取完整的上下文 Map。
     * <p>
     * 如果 Reactor Context 中不存在上下文数据，则回退到当前线程的 ThreadLocal 中读取，
     * 以兼容非响应式场景。
     * </p>
     *
     * @param contextView Reactor 上下文视图（只读）
     * @return 上下文数据的深拷贝 Map
     */
    public static Map<String, Object> getContextMap(ContextView contextView) {
        return copy(contextView.getOrDefault(LOCAL_CONTEXT_KEY, RequestLocalContextHolder.getLocalMap()));
    }

    /**
     * 对源 Map 进行深拷贝，确保键值对不会被外部修改影响。
     * <p>
     * 如果 source 不是 Map 类型，则返回空 Map。所有 key 会被转换为 String 类型。
     * </p>
     *
     * @param source 源数据对象，通常为 Map&lt;String, Object&gt;
     * @return 深拷贝后的新 Map
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> copy(Object source) {
        Map<String, Object> copy = new HashMap<>();
        if (source instanceof Map<?, ?> sourceMap) {
            sourceMap.forEach((key, value) -> {
                if (key != null) {
                    copy.put(String.valueOf(key), value);
                }
            });
        }
        return copy;
    }
}
