package org.apollo.data.gateway.infrastructure.framework.encrypt;


import org.apollo.data.gateway.infrastructure.framework.enums.AlgorithmEnum;

/**
 * description: 加密接口
 *
 * @author zhouxinlei
 * @since 2022-11-25 11:03:25
 */
public interface EncryptAlgorithm<T> {

    /**
     * 加密
     *
     * @param data          数据
     * @param algorithmName 算法名称
     * @param cryptoKey     加密key
     * @param cryptoIv      加密向量
     * @param publicKey     公钥
     * @param privateKey    私钥
     * @return T
     * @see AlgorithmEnum
     */
    <E> T encrypt(E data, String algorithmName, String cryptoKey, String cryptoIv, String publicKey, String privateKey);

    /**
     * 解密
     *
     * @param data          数据
     * @param algorithmName 算法名称
     * @param cryptoKey     加密key
     * @param cryptoIv      加密向量
     * @param publicKey     公钥
     * @param privateKey    私钥
     * @return T
     * @see AlgorithmEnum
     */
    T decrypt(String data, String algorithmName, String cryptoKey, String cryptoIv, String publicKey, String privateKey);

    /**
     * 唯一算法标识id
     *
     * @return String
     */
    String unionId();
}
