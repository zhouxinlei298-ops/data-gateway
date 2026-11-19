package org.apollo.data.gateway.infrastructure.framework.signature;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.github.sparkzxl.signature.core.CompositeSignatureCredentialResolver;
import com.github.sparkzxl.signature.core.LocalCsprngCredentialIssuer;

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
     * 组合 DB-backed source；后续可加入 REMOTE_REGISTRY。
     *
     * <p>注意：LOCAL_CSPRNG issuer 同时实现了 {@code SignatureCredentialSource} 且
     * {@code priority()=0}，与 DB source 相同；若按 {@code List<SignatureCredentialSource>}
     * 宽泛注入会把管理端签发用的 issuer 一并带入验签组合器，触发组合器
     * {@code duplicate credential source priority} 快速失败。验签凭据解析当前只认
     * DB-backed source，故此处显式注入具体类型。</p>
     *
     * @param applicationSignatureCredentialSource DB-backed 签名凭据来源
     * @return composite resolver
     */
    @Bean(destroyMethod = "close")
    public CompositeSignatureCredentialResolver signatureCredentialResolver(
            ApplicationSignatureCredentialSource applicationSignatureCredentialSource) {
        return new CompositeSignatureCredentialResolver(List.of(applicationSignatureCredentialSource));
    }
}
