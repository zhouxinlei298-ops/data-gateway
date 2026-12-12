package org.apollo.data.gateway.infrastructure.framework.utils;

import java.util.regex.Pattern;

/**
 * 请求日志敏感信息脱敏工具(性能优化 T1:HttpRequestLogHandler 入参脱敏)。
 *
 * <p>对请求入参文本做字段级掩码:
 * <ul>
 *     <li>密码/密钥/token 类字段(password、secret、token、authorization 等):值整体掩码;</li>
 *     <li>手机号字段(mobile、phone、telephone 等):保留前 3 位与后 4 位,中间掩码;</li>
 *     <li>自由文本中的 11 位手机号:保留前 3 位与后 4 位。</li>
 * </ul>
 *
 * <p>实现为轻量正则替换,兼容 JSON 与普通 key=value 文本;不解析 JSON 树,
 * 不改变非敏感内容,仅供访问日志脱敏使用。
 *
 * @author data-gateway 性能优化 T1
 */
public final class SensitiveDataMasker {

    /** 值整体掩码。 */
    public static final String MASKED = "***";

    private static final Pattern SECRET_FIELD_QUOTED =
            Pattern.compile("(?i)(\\\"?(?:(?:password|passwd|pwd|secret|access[_-]?key[_-]?secret|token|access[_-]?token|refresh[_-]?token|id[_-]?token|authorization))\\\"?\\s*[:=]\\s*\\\")([^\"]*)(\\\")");

    private static final Pattern SECRET_FIELD_BARE =
            Pattern.compile("(?i)(\\\"?(?:(?:password|passwd|pwd|secret|access[_-]?key[_-]?secret|token|access[_-]?token|refresh[_-]?token|id[_-]?token|authorization))\\\"?\\s*[:=]\\s*)([^\\s\",}\\]]+)");

    private static final Pattern PHONE_FIELD =
            Pattern.compile("(?i)(\\\"?(?:mobile|phone|phone[_-]?number|telephone|tel)\\\"?\\s*[:=]\\s*)(\\\"?)([0-9]{3})[0-9]{4}([0-9]{4})");

    private static final Pattern BARE_PHONE =
            Pattern.compile("(?<!\\d)(1[3-9]\\d)\\d{4}(\\d{4})(?!\\d)");

    private SensitiveDataMasker() {
    }

    /**
     * 对请求入参文本执行敏感信息掩码;输入为 null 时返回 null。
     *
     * @param input 请求入参原始文本
     * @return 脱敏后的文本
     */
    public static String mask(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        // 先处理带引号的值(保留闭引号),再处理裸值(如 password=abc)
        String masked = SECRET_FIELD_QUOTED.matcher(input).replaceAll("$1***$3");
        masked = SECRET_FIELD_BARE.matcher(masked).replaceAll("$1***");
        masked = PHONE_FIELD.matcher(masked).replaceAll("$1$2$3****$4");
        return BARE_PHONE.matcher(masked).replaceAll("$1****$2");
    }

}
