package org.apollo.gateway.common.constant;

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
     * 完整key: data-gateway:field_mapping:{tenantId}:{mappingId} -> obj
     */
    String FIELD_MAPPING = UNIFORM_PREFIX + "field_mapping:{}:{}";

    /**
     * 租户字段映射数据映射 前缀
     * 完整key: data-gateway:field_mapping:{tenantId}:*
     */
    String FIELD_MAPPING_TENANT = UNIFORM_PREFIX + "field_mapping:{}:*";

    /**
     * 应用映射 前缀
     * 完整key: data-gateway:application:{tenantId}:{appId} -> obj
     */
    String APPLICATION = UNIFORM_PREFIX + "application:{}:{}";

    /**
     * 应用映射 前缀
     * 完整key: data-gateway:application:{tenantId}:* -> obj
     */
    String APPLICATION_TENANT = UNIFORM_PREFIX + "application:{}:*";

    /**
     * 应用数据映射 前缀
     * 完整key: data-gateway:application_data:{appId} -> obj
     */
    String APPLICATION_DATA = UNIFORM_PREFIX + "application_data:{}";

    /**
     * API数据 前缀
     * 完整key: data-gateway:api_data:{tenantId}:{appId}:{modelCode} -> obj
     */
    String API_DATA = UNIFORM_PREFIX + "api_data:{}:{}:{}";


    /**
     * API数据 前缀
     * 完整key: data-gateway:api_data:{tenantId}:*
     */
    String API_DATA_TENANT = UNIFORM_PREFIX + "api_data:{}:*";


    /**
     * 订单模型匹配数据 前缀
     * 完整key: data-gateway:order_model_match:{modelCode}
     */
    String ORDER_MODEL_MATCH = UNIFORM_PREFIX + "order_model_match:{}:{}";


    /**
     * 订单工作流数据 前缀
     * 完整key: data-gateway:order_workflow:{tenantId}:{taskCode}
     */
    String ORDER_WORKFLOW_TENANT = UNIFORM_PREFIX + "order_workflow:{}:{}";

    /**
     * 订单工作流任务数据 前缀
     * 完整key: data-gateway:order_workflow_task:{tenantId}:{orderWorkflowId}
     */
    CharSequence ORDER_WORKFLOW_TASK_TENANT = UNIFORM_PREFIX + "order_workflow_task:{}:{}";


    /**
     * 订单实例数据 前缀
     * 完整key: data-gateway:order_instance:{tenantId}:{orderNo}
     */
    String ORDER_INSTANCE_TENANT = UNIFORM_PREFIX + "order_instance:{}:{}";


    /**
     * 订单实例任务数据 前缀
     * 完整key: data-gateway:order_instance_task:{tenantId}:{orderInstanceId}:{taskCode}
     */
    String ORDER_INSTANCE_TASK_TENANT = UNIFORM_PREFIX + "order_instance_task:{}:{}:{}";


    /**
     * 订单实例任务数据 匹配前缀
     * 完整key: data-gateway:order_instance_task:{tenantId}:{orderInstanceId}*
     */
    String ORDER_INSTANCE_TASK_TENANT_MATCH = UNIFORM_PREFIX + "order_instance_task:{}:{}*";
}
