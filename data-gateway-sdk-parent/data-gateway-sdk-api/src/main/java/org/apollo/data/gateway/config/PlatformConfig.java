package org.apollo.data.gateway.config;

import java.io.Serializable;
import java.util.List;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.InitializingBean;

/**
 * 对接平台配置
 *
 * @author zhouxinlei
 * @since 2023-12-12 14:32:23
 * @see Serializable
 */
@Getter
@Setter
@Accessors(chain = true)
public class PlatformConfig implements Serializable, InitializingBean {

    private static final long serialVersionUID = 2304453903464127449L;

    private String url;

    private List<Config> configs;

    /**
     * 兼容旧版平台的应用、租户及 SM4 参数配置。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     * @see Serializable
     */
    @Data
    public static class Config implements Serializable {

        private static final long serialVersionUID = -5936754992430736274L;

        private String appId;

        private String tenantId;

        private String sm4Key;

        private String sm4Iv;

        private String algorithm;

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void afterPropertiesSet() throws Exception {
        PlatformSecurityContextHolder.addAll(configs);
    }

}
