package org.apollo.data.gateway.infrastructure.framework.constant;

/**
 * 对外数据交换接口（exchangeData）的路径常量，是服务端路由路径的唯一所有者。
 * <p>
 * V1、V2、V3 三个版本入口统一以 exchangeData 命名，仅版本段不同；原 pushData 路径已下线，不再兼容。
 * {@code *_MAPPING} 为 Controller 类级前缀之后的相对路径，{@code *_PATH} 为含前缀的完整路径，
 * 供按请求路径判断的过滤器使用。客户端 SDK 的 {@code DataGatewayOperations} 持有同一份契约，
 * 两端一致性由 {@code OpenApiDataContractTest} 守卫。
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-12-26
 * @see org.apollo.data.gateway.interfaces.controller.openapi.DataController
 * @see org.apollo.data.gateway.infrastructure.framework.filter.RequestSignatureVerifyApiFilter
 */
public final class OpenApiPathConstant {

    /**
     * 对外数据面统一前缀。
     */
    public static final String OPENAPI_PATH_PREFIX = "/openapi";

    /**
     * V1 入口相对路径（无版本段）。
     */
    public static final String EXCHANGE_DATA_V1_MAPPING = "/exchangeData";

    /**
     * V2 入口相对路径。
     */
    public static final String EXCHANGE_DATA_V2_MAPPING = "/V2/exchangeData";

    /**
     * V3 入口相对路径，唯一的签名数据交换入口。
     */
    public static final String EXCHANGE_DATA_V3_MAPPING = "/V3/exchangeData";

    /**
     * V1 入口完整路径。
     */
    public static final String EXCHANGE_DATA_V1_PATH = OPENAPI_PATH_PREFIX + EXCHANGE_DATA_V1_MAPPING;

    /**
     * V2 入口完整路径。
     */
    public static final String EXCHANGE_DATA_V2_PATH = OPENAPI_PATH_PREFIX + EXCHANGE_DATA_V2_MAPPING;

    /**
     * V3 入口完整路径。
     */
    public static final String EXCHANGE_DATA_V3_PATH = OPENAPI_PATH_PREFIX + EXCHANGE_DATA_V3_MAPPING;

    private OpenApiPathConstant() {
    }
}
