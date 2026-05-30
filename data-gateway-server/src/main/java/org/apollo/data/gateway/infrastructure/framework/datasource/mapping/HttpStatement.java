package org.apollo.data.gateway.infrastructure.framework.datasource.mapping;

import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;

/**
 * description: 接口映射信息
 *
 * @param uri             接口
 * @param httpCommandType 接口类型；GET、POST、PUT、DELETE
 * @param auth            是否鉴权；true = 是、false = 否
 * @author zhouxinlei
 * @since 2025-06-16 14:59:37
 */
public record HttpStatement(String uri, HttpCommandType httpCommandType, boolean auth) {

}
