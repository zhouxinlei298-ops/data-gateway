package org.apollo.data.gateway.infrastructure.utils;

import cn.hutool.core.convert.Convert;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static java.util.Collections.emptyList;

/**
 * description: 字符串工具类
 *
 * @author zhouxinlei
 * @since 2023-09-05 17:03:34
 */
public class StrUtils {

    public static List<Long> strToLongList(String data) {
        if (StringUtils.isNotEmpty(data)) {
            String[] str = StringUtils.split(data, "|");
            Long[] strArrNum = Convert.toLongArray(str);
            return Arrays.asList(strArrNum);
        } else {
            return emptyList();
        }
    }

    public static List<String> strToList(String data) {
        if (StringUtils.isNotEmpty(data)) {
            String[] str = StringUtils.split(data, "|");
            return Arrays.asList(str);
        } else {
            return emptyList();
        }
    }

    public static String listToString(List<String> list) {
        String str = "";
        if (CollectionUtils.isNotEmpty(list)) {
            str = StringUtils.join(list, "|");
        }
        return str;
    }

    public static String longListToString(List<Long> list) {
        String str = "";
        if (CollectionUtils.isNotEmpty(list)) {
            str = StringUtils.join(list, "|");
        }
        return str;
    }

    public static String listToStringName(List<String> list) {
        String str = "";
        if (CollectionUtils.isNotEmpty(list)) {
            str = StringUtils.join(list, " ");
        }
        return str;
    }

    /**
     * 获取主体类型名称
     *
     * @param mainRoles 主体角色
     * @return String
     */
    public static String getMainRoleName(String mainRoles, Map<String, String> data) {
        if (StringUtils.isNotEmpty(mainRoles)) {
            String[] codes = mainRoles.split("\\|");
            List<String> names = new ArrayList<>();
            for (String code : codes) {
                String name = data.get(code);
                names.add(name);
            }
            return String.join("/", names);
        }
        return null;
    }

}
