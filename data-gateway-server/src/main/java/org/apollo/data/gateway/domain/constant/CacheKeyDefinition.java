package org.apollo.data.gateway.domain.constant;

/**
 * description: 用于统一管理和生成缓存的key， 避免多个项目使用的key重复
 *
 * @author zhouxinlei
 * @since 2024-04-18 11:26:23
 */
public interface CacheKeyDefinition {

    /**
     * 字典项 前缀
     * 完整key: {tenantId}:dict:{DICT_ID} -> obj
     */
    String DICT = "data_gateway_dict";

    /**
     * 字典项类型 前缀
     * 完整key: {tenantId}:dict_data_type:{DATA_TYPE} -> obj
     */
    String DICT_DATA_TYPE = "data_gateway_dict_data_type";


}
