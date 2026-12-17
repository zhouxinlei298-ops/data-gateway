package org.apollo.data.gateway.infrastructure.utils;

import cn.hutool.core.net.NetUtil;
import com.github.sparkzxl.core.util.NetworkUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * description: IpCidrValidator
 *
 * @author zhouxinlei
 * @since 2025-08-05 10:55:56
 */
@Slf4j
public class IpCidrValidator {

    // 匹配CIDR中的前缀部分（IPv4: 0-32，IPv6: 0-128）
    private static final Pattern IPV4_PREFIX_PATTERN = Pattern.compile("^(0|[1-9]|[1-2]\\d|3[0-2])$");
    private static final Pattern IPV6_PREFIX_PATTERN = Pattern.compile("^(0|[1-9]\\d?|1[0-1]\\d|12[0-8])$");

    /**
     * 判断IP字符串的类型（支持空白字符处理）
     */
    public static IpType getIpType(String ipStr) {
        if (ipStr == null) {
            return IpType.INVALID_IP_FORMAT;
        }
        // 去除前后空白
        String trimmed = ipStr.trim();
        if (trimmed.isEmpty()) {
            return IpType.INVALID_IP_FORMAT;
        }

        // 判断是否为CIDR（含/）
        String[] parts = trimmed.split("/");
        if (parts.length == 1) {
            // 无/，判断是否为精确IP
            return isExactIp(trimmed) ?
                    (isIpv4(trimmed) ? IpType.IPV4_EXACT : IpType.IPV6_EXACT) :
                    IpType.INVALID_IP_FORMAT;
        } else if (parts.length == 2) {
            // 有/，判断是否为CIDR
            String ipPart = parts[0];
            String prefixPart = parts[1];
            if (!isExactIp(ipPart)) {
                return IpType.INVALID_IP_FORMAT;
            }
            // 校验前缀
            if (isIpv4(ipPart)) {
                return IPV4_PREFIX_PATTERN.matcher(prefixPart).matches() ?
                        IpType.IPV4_CIDR : IpType.INVALID_PREFIX;
            } else {
                return IPV6_PREFIX_PATTERN.matcher(prefixPart).matches() ?
                        IpType.IPV6_CIDR : IpType.INVALID_PREFIX;
            }
        } else {
            // 多个/，无效CIDR格式
            return IpType.INVALID_CIDR_FORMAT;
        }
    }

    /**
     * 判断是否为精确IP（IPv4或IPv6）
     * 利用Java标准库InetAddress验证，比纯正则更可靠
     */
    public static boolean isExactIp(String ip) {
        try {
            InetAddress.getByName(ip);
            return true;
        } catch (UnknownHostException e) {
            return false;
        }
    }

    /**
     * 判断是否为IPv4地址
     */
    public static boolean isIpv4(String ip) {
        try {
            InetAddress addr = InetAddress.getByName(ip);
            return addr instanceof java.net.Inet4Address;
        } catch (UnknownHostException e) {
            return false;
        }
    }

    /**
     * 判断是否为IPv6地址
     */
    public static boolean isIpv6(String ip) {
        try {
            InetAddress addr = InetAddress.getByName(ip);
            return addr instanceof java.net.Inet6Address;
        } catch (UnknownHostException e) {
            return false;
        }
    }

    /**
     * 判断是否为CIDR网段
     */
    public static boolean isCidr(String cidr) {
        IpType type = getIpType(cidr);
        return type == IpType.IPV4_CIDR || type == IpType.IPV6_CIDR;
    }

    /**
     * 判断是否为合法的 IP 地址或 CIDR 网段（IPv4/IPv6）。
     *
     * @param ipStr IP 或 CIDR 字符串
     * @return true-格式合法；false-无效 IP/前缀/CIDR 格式
     */
    public static boolean isValidIpOrCidr(String ipStr) {
        IpType type = getIpType(ipStr);
        return type == IpType.IPV4_EXACT || type == IpType.IPV6_EXACT
                || type == IpType.IPV4_CIDR || type == IpType.IPV6_CIDR;
    }

    /**
     * 校验当前请求IP是否符合访问规则
     *
     * @param request          当前请求对象
     * @param ipAccessRuleList IP访问规则列表
     * @return true-校验通过，false-校验不通过
     */
    public static boolean validateIpAccess(HttpServletRequest request, List<IpAccessRule> ipAccessRuleList) {
        // 1. 获取客户端信息（IP、端口、协议）
        String clientIp = NetworkUtil.getIpAddress(request);
        return validateIpAccess(clientIp, ipAccessRuleList);
    }

    /**
     * 校验当前请求IP是否符合访问规则
     *
     * @param clientIp         客户端IP
     * @param ipAccessRuleList IP访问规则列表
     * @return true-校验通过，false-校验不通过
     */
    public static boolean validateIpAccess(String clientIp, List<IpAccessRule> ipAccessRuleList) {
        log.info("clientIp:{}", clientIp);
        // 2. 查询所有启用状态的规则（仅处理status=1的有效规则）
        if (CollectionUtils.isEmpty(ipAccessRuleList)) {
            return true;
        }
        if (StringUtils.isBlank(clientIp)) {
            return false;
        }
        if (NetUtil.isInnerIP(clientIp)) {
            return true;
        }
        // 3. 遍历规则进行匹配
        for (IpAccessRule rule : ipAccessRuleList) {
            String cidrIp = rule.getCidrIp();
            if (StringUtils.isBlank(cidrIp)) {
                continue;
            }
            if (IpCidrValidator.isCidr(cidrIp)) {
                if (NetUtil.isInRange(clientIp, cidrIp)) {
                    return true;
                }
            } else if (IpCidrValidator.isExactIp(cidrIp)) {
                if (Strings.CS.equals(clientIp, cidrIp)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * IP类型枚举（包含更详细的错误信息）
     */
    public enum IpType {
        // IPv4精确地址
        IPV4_EXACT,
        // IPv6精确地址
        IPV6_EXACT,
        // IPv4 CIDR网段
        IPV4_CIDR,
        // IPv6 CIDR网段
        IPV6_CIDR,
        // IP格式无效
        INVALID_IP_FORMAT,
        // 前缀长度无效
        INVALID_PREFIX,
        // CIDR格式错误（如多个/）
        INVALID_CIDR_FORMAT
    }
}
