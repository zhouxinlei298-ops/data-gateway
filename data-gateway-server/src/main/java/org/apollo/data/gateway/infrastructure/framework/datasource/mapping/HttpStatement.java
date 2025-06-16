package org.apollo.data.gateway.infrastructure.framework.datasource.mapping;

import lombok.Getter;
import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;

/**
 * description: 接口映射信息
 *
 * @author zhouxinlei
 * @since 2025-06-16 14:59:37
 */
@Getter
public class HttpStatement {

    /**
     * 接口
     */
    private final String uri;
    /**
     * 接口类型；GET、POST、PUT、DELETE
     */
    private final HttpCommandType httpCommandType;
    /**
     * 是否鉴权；true = 是、false = 否
     */
    private final boolean auth;

    public HttpStatement(String uri, HttpCommandType httpCommandType, boolean auth) {
        this.uri = uri;
        this.httpCommandType = httpCommandType;
        this.auth = auth;
    }

}
