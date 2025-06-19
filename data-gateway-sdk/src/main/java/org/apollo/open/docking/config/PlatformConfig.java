package org.apollo.open.docking.config;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.InitializingBean;

import java.io.Serializable;
import java.util.List;

/**
 * description: 对接平台配置
 *
 * @author zhouxinlei
 * @since 2023-12-12 14:32:23
 */
@Getter
@Setter
@Accessors(chain = true)
public class PlatformConfig implements Serializable, InitializingBean {

    private static final long serialVersionUID = 2304453903464127449L;
    private String url;
    private List<Config> configs;

    @Data
    public static class Config implements Serializable {

        private static final long serialVersionUID = -5936754992430736274L;
        @ApiModelProperty("appId")
        private String appId;

        @ApiModelProperty("tenantId")
        private String tenantId;

        @ApiModelProperty("对称密钥信息")
        private String sm4Key;

        @ApiModelProperty("对称偏移量")
        private String sm4Iv;

        @ApiModelProperty("加密模式算法")
        private String algorithm;
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        PlatformSecurityContextHolder.addAll(configs);
    }
}
