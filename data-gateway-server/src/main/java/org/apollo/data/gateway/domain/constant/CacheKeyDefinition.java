package org.apollo.data.gateway.domain.constant;

/**
 * description: 用于统一管理和生成缓存的key， 避免多个项目使用的key重复
 *
 * @author zhouxinlei
 * @since 2024-04-18 11:26:23
 */
public interface CacheKeyDefinition {

    /**
     * 缓存统一前缀
     */
    String UNIFORM_PREFIX = "data-gateway:";

    /**
     * data-gateway:login_user_token:{token}
     */
    String AUTH_USER_TOKEN = UNIFORM_PREFIX + "login_user_token:{}";

    /**
     * 字典项 前缀
     * 完整key: data-gateway:dict:{dictId} -> obj
     */
    String DICT = UNIFORM_PREFIX + "dict";

    /**
     * 字典项类型 前缀
     * 完整key: data-gateway:dict_data_type:{dataType} -> obj
     */
    String DICT_DATA_TYPE = UNIFORM_PREFIX + "dict_data_type";

    /**
     * 字段映射数据映射 前缀
     * 完整key: data-gateway:{tenantId}:field_mapping:{mappingId} -> obj
     */
    String FIELD_MAPPING = UNIFORM_PREFIX + "{}:field_mapping:{}";

    /**
     * 应用映射 前缀
     * 完整key: data-gateway:{tenantId}:application:{appId} -> obj
     */
    String APPLICATION = UNIFORM_PREFIX + "{}:application:{}";

    /**
     * 应用数据映射 前缀
     * 完整key: data-gateway:{tenantId}:application_data:{appId} -> obj
     */
    String APPLICATION_DATA = UNIFORM_PREFIX + "{}:application_data:{}";


    /**
     * API数据 前缀
     * 完整key: data-gateway:{tenantId}:api_data:{appId}:{modelCode} -> obj
     */
    String API_DATA = UNIFORM_PREFIX + "{}:api_data:app_id:{}:model_code:{}";

}
