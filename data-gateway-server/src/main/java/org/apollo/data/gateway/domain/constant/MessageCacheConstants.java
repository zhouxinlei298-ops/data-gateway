package org.apollo.data.gateway.domain.constant;

/**
 * description: 短信缓存常量类
 *
 * @author zhouxinlei
 * @since 2023-11-30 10:55:48
 */
public interface MessageCacheConstants {

    Long FIVE_MINUTE_CACHE_TIME = 5 * 60L;

    /**
     * 短信服务缓存前缀
     */
    String SMS_CACHE_PREFIX_KEY = "sms";

}
