package org.apollo.data.gateway.infrastructure.framework.encrypt;

import com.google.common.collect.Maps;
import org.apache.commons.collections4.CollectionUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 加密算法工厂
 * 自动发现所有 EncryptAlgorithm Spring Bean，按 unionId() 建立索引
 *
 * @author zhouxinlei
 * @since 2025-06-11
 */
@Component
public class EncryptAlgorithmFactory {

    private final Map<String, EncryptAlgorithm<?>> algorithmMap = Maps.newHashMap();

    public EncryptAlgorithmFactory(List<EncryptAlgorithm<?>> algorithms) {
        if (CollectionUtils.isNotEmpty(algorithms)) {
            algorithms.forEach(algorithm ->
                    algorithmMap.put(algorithm.unionId(), algorithm)
            );
        }
    }

    /**
     * 根据加密类型获取算法实例
     *
     * @param cryptoType 加密类型（如 "SM4"、"RSA"）
     * @return 加密算法实例
     */
    @SuppressWarnings("unchecked")
    public <T> EncryptAlgorithm<T> getAlgorithm(String cryptoType) {
        EncryptAlgorithm<?> algorithm = algorithmMap.get(cryptoType);
        ArgumentAssert.notNull(algorithm, "未知加密算法: " + cryptoType);
        return (EncryptAlgorithm<T>) algorithm;
    }
}
