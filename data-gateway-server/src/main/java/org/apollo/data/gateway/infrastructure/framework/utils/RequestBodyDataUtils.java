package org.apollo.data.gateway.infrastructure.framework.utils;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.TypeReference;
import com.github.sparkzxl.core.json.JsonUtils;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;

import java.lang.reflect.Type;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * RequestBodyData 数据处理工具类
 * <p>
 * 提供统一的 RequestBodyData 类型判断、转换和解析方法，
 * 消除各 Filter/Executor/Processor 中重复的类型判断逻辑。
 *
 * @author zhouxinlei
 * @since 2026-04-18
 */
public class RequestBodyDataUtils {

    private static final TypeReference<Map<String, Object>> MAP_TYPE_REFERENCE =
            new TypeReference<>() {
                @Override
                public Type getType() {
                    return super.getType();
                }
            };

    /**
     * 将 RequestBodyData 转换为字符串
     * <p>
     * 如果 bodyType 是 STRING 类型或 body 本身就是 String 实例，直接转换为字符串；
     * 否则转换为 JSON 字符串。
     *
     * @param bodyData 请求Body数据
     * @return 字符串格式的body数据，bodyData为null时返回null
     */
    public static String convertBodyToString(RequestBodyData bodyData) {
        if (bodyData == null) {
            return null;
        }
        Object body = bodyData.getBody();
        if (body instanceof String || bodyData.getBodyType().isString()) {
            return Convert.toStr(body);
        }
        return JsonUtils.getJson().toJson(body);
    }

    /**
     * 将 RequestBodyData 解析为 Map
     * <p>
     * 如果 bodyType 是 JSON 或 OBJECT 类型，将 body 解析为 Map；
     * 如果是 JSON_ARRAY 类型，返回数组第一个元素的 Map；
     * 其他类型返回空 Map。
     *
     * @param bodyData 请求Body数据
     * @return Map格式的body数据
     */
    public static Map<String, Object> convertBodyToMap(RequestBodyData bodyData) {
        if (bodyData == null || bodyData.getBody() == null) {
            return Collections.emptyMap();
        }

        Object body = bodyData.getBody();
        SchemaFieldTypeEnum bodyType = bodyData.getBodyType();

        if (bodyType.isJsonObject()) {
            return JsonUtils.getJson().toMap(body);
        } else if (bodyType.isJsonArray()) {
            List<Map<String, Object>> mapList = JsonUtils.getJson().toJavaList(
                    JsonUtils.getJson().toJson(body), MAP_TYPE_REFERENCE);
            if (mapList != null && !mapList.isEmpty()) {
                return mapList.getFirst();
            }
        }
        return Collections.emptyMap();
    }

    /**
     * 判断 RequestBodyData 是否为字符串类型（bodyType 为 STRING 或 body 为 String 实例）
     *
     * @param bodyData 请求Body数据
     * @return true if STRING type or body is String instance
     */
    public static boolean isStringBody(RequestBodyData bodyData) {
        if (bodyData == null) {
            return false;
        }
        Object body = bodyData.getBody();
        return body instanceof String || (bodyData.getBodyType() != null && bodyData.getBodyType().isString());
    }
}
