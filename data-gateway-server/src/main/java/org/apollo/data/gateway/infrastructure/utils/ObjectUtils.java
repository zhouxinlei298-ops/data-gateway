package org.apollo.data.gateway.infrastructure.utils;

import cn.hutool.core.util.ObjectUtil;

/**
 * description: 对象工具类增强
 *
 * @author zhouxinlei
 * @since 2025-07-10 14:11:55
 */
public class ObjectUtils extends ObjectUtil {

    /**
     * 是否为基本类型，包括包装类型和非包装类型
     *
     * @param obj 数据
     * @return boolean
     */
    public static boolean isPrimitiveWrapperOrString(Object obj) {
        if (obj == null) {
            return false;
        }
        Class<?> clazz = obj.getClass();
        return (
                clazz == String.class ||
                        clazz == Boolean.class ||
                        clazz == Character.class ||
                        clazz == Byte.class ||
                        clazz == Short.class ||
                        clazz == Integer.class ||
                        clazz == Long.class ||
                        clazz == Float.class ||
                        clazz == Double.class
        );
    }

}
