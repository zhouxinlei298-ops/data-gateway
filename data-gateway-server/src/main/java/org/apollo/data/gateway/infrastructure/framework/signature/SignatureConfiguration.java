package org.apollo.data.gateway.infrastructure.framework.signature;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.github.sparkzxl.signature.core.CompositeSignatureCredentialResolver;
import com.github.sparkzxl.signature.core.LocalCsprngCredentialIssuer;
import com.github.sparkzxl.signature.core.SignatureCredentialSource;

import java.time.Clock;
import java.util.List;

/**
 * 请求签名组件配置。
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
@Configuration
@EnableConfigurationProperties({SignatureProperties.class, SignatureCredentialCryptoProperties.class})
public class SignatureConfiguration {

    /**
     * 管理面首版凭据签发器；只由管理接口引用。
     *
     * @return LOCAL_CSPRNG issuer
     */
    @Bean(destroyMethod = "close")
    public LocalCsprngCredentialIssuer localCsprngCredentialIssuer() {
        return new LocalCsprngCredentialIssuer();
    }

    /**
     * 管理端 secret 的 AES-GCM 加密器。
     *
     * @param properties 加密口令配置
     * @return AES-GCM cipher
     */
    @Bean(destroyMethod = "close")
    public SignatureSecretCipher signatureSecretCipher(SignatureCredentialCryptoProperties properties) {
        return new SignatureSecretCipher(properties.getSecretEncryptionKey());
    }

    /**
     * 统一时钟来源，便于时间窗口测试与服务端时钟替换。
     *
     * @return UTC系统时钟
     */
    @Bean
    public Clock signatureClock() {
        return Clock.systemUTC();
    }

    /**
     * 组合 DB-backed source；后续可加入 LOCAL_CSPRNG / REMOTE_REGISTRY。
     *
     * @param sources 注入的签名凭据来源
     * @return composite resolver
     */
    @Bean(destroyMethod = "close")
    public CompositeSignatureCredentialResolver signatureCredentialResolver(
            List<SignatureCredentialSource> sources) {
        return new CompositeSignatureCredentialResolver(sources);
    }
}
