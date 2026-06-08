package org.apollo.data.gateway.infrastructure.framework.datasource.mapping;

import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;

/**
 * description: HTTP接口映射信息，封装目标接口的URI、请求方法和鉴权标识。
 * <p>
 * 作为RPC执行器的请求描述对象，定义了向目标应用发起HTTP请求所需的基础信息。
 *
 * @param uri             目标接口的URI地址
 * @param httpCommandType HTTP请求方法类型，如 GET、POST、PUT、DELETE
 * @param auth            是否需要鉴权，true表示需要鉴权，false表示无需鉴权
 * @author zhouxinlei
 * @since 2025-06-16 14:59:37
 */
public record HttpStatement(String uri, HttpCommandType httpCommandType, boolean auth) {

}
