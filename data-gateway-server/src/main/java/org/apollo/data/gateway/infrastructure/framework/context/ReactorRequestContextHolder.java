package org.apollo.data.gateway.infrastructure.framework.context;

import com.github.sparkzxl.core.constant.BaseContextConstants;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import reactor.util.context.Context;
import reactor.util.context.ContextView;

import java.util.HashMap;
import java.util.Map;

/**
 * Bridges Reactor Context to the legacy RequestLocalContextHolder ThreadLocal.
 */
public final class ReactorRequestContextHolder {

    private static final String LOCAL_CONTEXT_KEY = ReactorRequestContextHolder.class.getName() + ".LOCAL_CONTEXT";

    private ReactorRequestContextHolder() {
    }

    public static Context withThreadLocal(Context context) {
        return withContextMap(context, RequestLocalContextHolder.getLocalMap());
    }

    public static Context withContextMap(Context context, Map<String, Object> localMap) {
        return context.put(LOCAL_CONTEXT_KEY, copy(localMap));
    }

    public static Context withTenantId(Context context, String tenantId) {
        Map<String, Object> localMap = getContextMap(context);
        localMap.put(BaseContextConstants.TENANT_ID, tenantId);
        return withContextMap(context, localMap);
    }

    public static String getTenantId(ContextView contextView) {
        Object tenantId = getContextMap(contextView).get(BaseContextConstants.TENANT_ID);
        return tenantId == null ? "" : String.valueOf(tenantId);
    }

    public static Map<String, Object> getContextMap(ContextView contextView) {
        return copy(contextView.getOrDefault(LOCAL_CONTEXT_KEY, RequestLocalContextHolder.getLocalMap()));
    }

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
