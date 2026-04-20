package org.apollo.data.gateway.infrastructure.framework.encrypt;

import lombok.Builder;
import lombok.Getter;
import org.apollo.gateway.common.entity.ApplicationData;

/**
 * 加密上下文参数
 * 封装加密/解密所需的全部配置参数，替代接口中多个独立参数的传递方式
 *
 * @author zhouxinlei
 * @since 2025-06-11
 */
@Getter
@Builder
public class CryptoContext {

    private final String algorithmName;
    private final String cryptoKey;
    private final String cryptoIv;
    private final String publicKey;
    private final String privateKey;

    /**
     * 从 ApplicationData 构建加密上下文
     *
     * @param appData 应用数据信息
     * @return CryptoContext
     */
    public static CryptoContext from(ApplicationData appData) {
        return CryptoContext.builder()
                .algorithmName(appData.getCryptoAlgorithmName())
                .cryptoKey(appData.getCryptoKey())
                .cryptoIv(appData.getCryptoIv())
                .publicKey(appData.getPublicKey())
                .privateKey(appData.getPrivateKey())
                .build();
    }
}
