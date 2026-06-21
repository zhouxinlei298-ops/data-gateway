package org.apollo.data.gateway.infrastructure.framework.utils;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.util.Base64;

/**
 * SM4国密对称加解密工具类。
 * <p>
 * 基于BouncyCastle提供SM4算法的加解密能力，支持ECB和CBC两种模式。
 * 提供密钥生成、加密、解密的完整工具方法，默认使用SM4/ECB/PKCS5PADDING算法。
 *
 * @author zhouxinlei
 * @since 2025-06-11 14:04:27
 */
public class Sm4Util {
    /**
     * SM4算法名称
     */
    public static final String ALGORITHM_NAME = "SM4";
    /**
     * 默认密钥种子
     */
    public static final String DEFAULT_KEY = "random_seed";
    /**
     * 默认算法（SM4/ECB/PKCS5PADDING）
     */
    public static final String DEFAULT_ALGORITHM = "SM4/ECB/PKCS5PADDING";
    /**
     * 默认密钥长度：128位（32位16进制）；也支持256位（64位16进制）
     */
    public static final int DEFAULT_KEY_SIZE = 128;

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    /**
     * 使用默认种子和默认密钥长度生成SM4密钥
     *
     * @return SM4密钥字节数组
     * @throws NoSuchAlgorithmException SHA1PRNG算法不可用
     * @throws NoSuchProviderException  BouncyCastle提供者未注册
     */
    public static byte[] generateKey() throws NoSuchAlgorithmException, NoSuchProviderException {
        return generateKey(DEFAULT_KEY, DEFAULT_KEY_SIZE);
    }

    /**
     * 使用指定种子和默认密钥长度生成SM4密钥
     *
     * @param seed 密钥种子字符串
     * @return SM4密钥字节数组
     * @throws NoSuchAlgorithmException SHA1PRNG算法不可用
     * @throws NoSuchProviderException  BouncyCastle提供者未注册
     */
    public static byte[] generateKey(String seed) throws NoSuchAlgorithmException, NoSuchProviderException {
        return generateKey(seed, DEFAULT_KEY_SIZE);
    }

    /**
     * 使用默认种子和密钥长度生成SM4密钥，并返回Base64编码字符串
     *
     * @return Base64编码的SM4密钥字符串
     * @throws NoSuchAlgorithmException SHA1PRNG算法不可用
     * @throws NoSuchProviderException  BouncyCastle提供者未注册
     */
    public static String getKey() throws NoSuchAlgorithmException, NoSuchProviderException {
        return Base64.getEncoder().encodeToString(generateKey(DEFAULT_KEY, DEFAULT_KEY_SIZE));
    }

    /**
     * 使用指定种子和密钥长度生成SM4密钥
     *
     * @param seed    密钥种子字符串，为null或空时使用随机种子
     * @param keySize 密钥长度（位），如128、256
     * @return SM4密钥字节数组
     * @throws NoSuchAlgorithmException SHA1PRNG算法不可用
     * @throws NoSuchProviderException  BouncyCastle提供者未注册
     */
    public static byte[] generateKey(String seed, int keySize) throws NoSuchAlgorithmException, NoSuchProviderException {
        KeyGenerator kg = KeyGenerator.getInstance(ALGORITHM_NAME, BouncyCastleProvider.PROVIDER_NAME);
        SecureRandom random = SecureRandom.getInstance("SHA1PRNG");
        if (null != seed && !"".equals(seed)) {
            random.setSeed(seed.getBytes());
        }
        kg.init(keySize, random);
        return kg.generateKey().getEncoded();
    }

    /**
     * 使用指定算法加密数据
     *
     * @param algorithmName 算法名称，如"SM4/ECB/PKCS5PADDING"或"SM4/CBC/PKCS5PADDING"
     * @param key           SM4密钥字节数组
     * @param iv            初始化向量字节数组，ECB模式可为null
     * @param data          待加密的明文字节数组
     * @return 加密后的密文字节数组
     * @throws Exception 加密过程中的异常
     */
    public static byte[] encrypt(String algorithmName, byte[] key, byte[] iv, byte[] data) throws Exception {
        return sm4core(algorithmName, Cipher.ENCRYPT_MODE, key, iv, data);
    }

    /**
     * 使用默认ECB模式加密数据
     *
     * @param key  Base64编码的SM4密钥字符串
     * @param data 待加密的明文字符串
     * @return Base64编码的密文字符串
     * @throws Exception 加密过程中的异常
     */
    public static String encrypt(String key, String data) throws Exception {
        return encryptToBase64String(DEFAULT_ALGORITHM, Base64.getDecoder().decode(key), null, data.getBytes());
    }

    /**
     * 使用指定算法加密数据并返回Base64编码字符串
     *
     * @param algorithmName 算法名称
     * @param key           SM4密钥字节数组
     * @param iv            初始化向量字节数组，ECB模式可为null
     * @param data          待加密的明文字节数组
     * @return Base64编码的密文字符串
     * @throws Exception 加密过程中的异常
     */
    public static String encryptToBase64String(String algorithmName, byte[] key, byte[] iv, byte[] data) throws Exception {
        byte[] bytes = sm4core(algorithmName, Cipher.ENCRYPT_MODE, key, iv, data);
        return Base64.getEncoder().encodeToString(bytes);
    }

    /**
     * 使用指定算法解密数据
     *
     * @param algorithmName 算法名称
     * @param key           SM4密钥字节数组
     * @param iv            初始化向量字节数组，ECB模式可为null
     * @param data          待解密的密文字节数组
     * @return 解密后的明文字节数组
     * @throws Exception 解密过程中的异常
     */
    public static byte[] decrypt(String algorithmName, byte[] key, byte[] iv, byte[] data) throws Exception {
        return sm4core(algorithmName, Cipher.DECRYPT_MODE, key, iv, data);
    }

    /**
     * 使用默认ECB模式解密数据
     *
     * @param key  Base64编码的SM4密钥字符串
     * @param data Base64编码的密文字符串
     * @return 解密后的明文字符串
     * @throws Exception 解密过程中的异常
     */
    public static String decrypt(String key, String data) throws Exception {
        return new String(decryptFromBase64String(DEFAULT_ALGORITHM, Base64.getDecoder().decode(key), null, data));
    }

    /**
     * 使用指定算法解密Base64编码的密文
     *
     * @param algorithmName 算法名称
     * @param key           SM4密钥字节数组
     * @param iv            初始化向量字节数组，ECB模式可为null
     * @param base64String  Base64编码的密文字符串
     * @return 解密后的明文字节数组
     * @throws Exception 解密过程中的异常
     */
    public static byte[] decryptFromBase64String(String algorithmName, byte[] key, byte[] iv, String base64String) throws Exception {
        byte[] decode = Base64.getDecoder().decode(base64String);
        return sm4core(algorithmName, Cipher.DECRYPT_MODE, key, iv, decode);
    }

    private static byte[] sm4core(String algorithmName, int type, byte[] key, byte[] iv, byte[] data) throws Exception {
        Cipher cipher = Cipher.getInstance(algorithmName, BouncyCastleProvider.PROVIDER_NAME);
        Key sm4Key = new SecretKeySpec(key, ALGORITHM_NAME);
        if (algorithmName.contains("/ECB/")) {
            cipher.init(type, sm4Key);
        } else {
            IvParameterSpec ivParameterSpec = new IvParameterSpec(iv);
            cipher.init(type, sm4Key, ivParameterSpec);
        }
        return cipher.doFinal(data);
    }
}
