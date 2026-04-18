package org.apollo.data.gateway.infrastructure.framework.encrypt;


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
     * @param data    数据
     * @param context 加密上下文参数
     * @return T
     */
    <E> T encrypt(E data, CryptoContext context);

    /**
     * 解密
     *
     * @param data    数据
     * @param context 加密上下文参数
     * @return T
     */
    T decrypt(String data, CryptoContext context);

    /**
     * 唯一算法标识id
     *
     * @return String
     */
    String unionId();

    /**
     * 校验加密所需的参数
     * 各算法实现根据自身需要覆写此方法
     *
     * @param context 加密上下文参数
     */
    default void validateForEncrypt(CryptoContext context) {
    }

    /**
     * 校验解密所需的参数
     * 各算法实现根据自身需要覆写此方法
     *
     * @param context 加密上下文参数
     */
    default void validateForDecrypt(CryptoContext context) {
    }
}
