package org.apollo.data.gateway.infrastructure.framework.signature;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 签名算法注册表。后续 HMAC-SM3、SM2、RSA 按算法名追加到 Spring 容器即可。
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
@Component
public class SignatureAlgorithmFactory {

    private final Map<String, SignatureAlgorithm> algorithms = new HashMap<>();

    public SignatureAlgorithmFactory(List<SignatureAlgorithm> signatureAlgorithms) {
        signatureAlgorithms.forEach(algorithm -> algorithms.put(algorithm.algorithm(), algorithm));
    }

    /**
     * 按协议算法名获取实现。
     *
     * @param algorithm 协议算法名
     * @return 算法实现，不存在时返回 null
     */
    public SignatureAlgorithm getAlgorithm(String algorithm) {
        return algorithms.get(algorithm);
    }
}
