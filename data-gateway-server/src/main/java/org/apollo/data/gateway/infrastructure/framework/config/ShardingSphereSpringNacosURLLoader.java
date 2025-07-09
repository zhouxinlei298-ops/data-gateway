package org.apollo.data.gateway.infrastructure.framework.config;

import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.nacos.api.exception.NacosException;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.shardingsphere.infra.url.spi.ShardingSphereURLLoader;
import org.phoenix.core.spring.SpringContextUtils;
import org.phoenix.core.support.BizException;
import org.springframework.stereotype.Component;

import java.util.Properties;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-07-09 18:41:57
 */
@Slf4j
@Component
public final class ShardingSphereSpringNacosURLLoader implements ShardingSphereURLLoader {

    private static final Long TIMEOUT = 3000L;

    @Override
    @SneakyThrows(BizException.class)
    public String load(final String configurationSubject, final Properties queryProps) {
        NacosConfigManager nacosConfigManager = SpringContextUtils.getBean(NacosConfigManager.class);
        String group = SpringContextUtils.getProperty("nacos.group");
        try {
            String content = nacosConfigManager.getConfigService().getConfig("sharding-jdbc.yaml", group, TIMEOUT);
            // 替换掉额外加的#符号
            return content.replaceAll("(?<=- )#", " ");
        } catch (NacosException e) {
            log.error("加载异常:", e);
        }
        return "";
    }

    @Override
    public String getType() {
        return "nacos:";
    }

}
