package org.apollo.gateway.common.constant;

/**
 * description: 短信缓存常量类
 *
 * @author zhouxinlei
 * @since 2023-11-30 10:55:48
 */
public interface MessageCacheConstants {

    /**
     * 短信服务缓存前缀
     */
    String SMS_CACHE_PREFIX_KEY = "sms";

    /**
     * 短信发送频控前缀；键中不包含模板或短信类型，避免换模板绕过限制。
     */
    String SMS_SEND_RATE_LIMIT_PREFIX_KEY = "sms:send-rate-limit";

}
