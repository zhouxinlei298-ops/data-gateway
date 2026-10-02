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
     * data-gateway:login_captcha:{captchaKey}
     */
    String LOGIN_CAPTCHA = UNIFORM_PREFIX + "login_captcha:{}";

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
     * 应用环境变量 前缀
     * 完整key: data-gateway:environment_variable:{appId} -> list
     */
    String ENVIRONMENT_VARIABLE = UNIFORM_PREFIX + "environment_variable:{}";

    /**
     * IP访问规则 前缀
     * 完整key: data-gateway:ip_access_rule:{appId} -> list
     */
    String IP_ACCESS_RULE = UNIFORM_PREFIX + "ip_access_rule:{}";

    /**
     * API数据 前缀
     * 完整key: data-gateway:api_data:{tenantId}:{appId}:{modelCode} -> obj
     */
    String API_DATA = UNIFORM_PREFIX + "api_data:{}:{}:{}";

    /**
     * API数据 匹配前缀（按租户）
     * 完整key: data-gateway:api_data:{tenantId}:*
     */
    String API_DATA_TENANT = UNIFORM_PREFIX + "api_data:{}:*";

    /**
     * 数据转换任务列表 前缀
     * 完整key: data-gateway:transform_task_list:{tenantId}:{appId}:{modelCode} -> list
     */
    String TRANSFORM_TASK_LIST = UNIFORM_PREFIX + "transform_task_list:{}:{}:{}";

    /**
     * 数据转换任务列表 匹配前缀
     * 完整key: data-gateway:transform_task_list:{tenantId}:*
     */
    String TRANSFORM_TASK_LIST_TENANT = UNIFORM_PREFIX + "transform_task_list:{}:*";

    /**
     * 数据转换任务导入分布式锁
     * 完整key: data-gateway:transform_task_import_lock:{tenantId} -> ownerToken
     */
    String TRANSFORM_TASK_IMPORT_LOCK = UNIFORM_PREFIX + "transform_task_import_lock:{}";

    /**
     * API接口定义 前缀
     * 完整key: data-gateway:api:{tenantId}:{appId}:{modelCode} -> obj
     */
    String API = UNIFORM_PREFIX + "api:{}:{}:{}";

    /**
     * API接口定义 匹配前缀
     * 完整key: data-gateway:api:{tenantId}:*
     */
    String API_TENANT = UNIFORM_PREFIX + "api:{}:*";

    /**
     * 值映射规则 前缀
     * 完整key: data-gateway:value_mapping:{tenantId}:{valueMappingId} -> Map<String, String>
     */
    String VALUE_MAPPING = UNIFORM_PREFIX + "value_mapping:{}:{}";

    /**
     * 工作流触发规则列表
     * 完整key: data-gateway:workflow_trigger_list:{modelCode}
     */
    String WORKFLOW_TRIGGER_LIST = UNIFORM_PREFIX + "workflow_trigger_list:{}";

    /**
     * 工作流触发规则列表匹配前缀
     * 完整key: data-gateway:workflow_trigger_list:*
     */
    String WORKFLOW_TRIGGER_LIST_ALL = UNIFORM_PREFIX + "workflow_trigger_list:*";

    /**
     * 工作流运行期模型路由
     * 完整key: data-gateway:workflow-route-model:{modelCode}
     */
    String WORKFLOW_ROUTE_MODEL = UNIFORM_PREFIX + "workflow-route-model:{}";

    /**
     * 工作流运行期模型路由全量匹配前缀
     * 完整key: data-gateway:workflow-route-model:*
     */
    String WORKFLOW_ROUTE_MODEL_ALL = UNIFORM_PREFIX + "workflow-route-model:*";

    /**
     * 工作流运行期定义路由
     * 完整key: data-gateway:workflow-route-definition:{workflowId}
     */
    String WORKFLOW_ROUTE_DEFINITION = UNIFORM_PREFIX + "workflow-route-definition:{}";

    /**
     * 工作流运行期定义路由全量匹配前缀
     * 完整key: data-gateway:workflow-route-definition:*
     */
    String WORKFLOW_ROUTE_DEFINITION_ALL = UNIFORM_PREFIX + "workflow-route-definition:*";

    /**
     * 工作流上下文字段列表
     * 完整key: data-gateway:workflow_context_field_list:{workflowId}
     */
    String WORKFLOW_CONTEXT_FIELD_LIST = UNIFORM_PREFIX + "workflow_context_field_list:{}";

    /**
     * 工作流任务节点列表
     * 完整key: data-gateway:workflow_node_list:{workflowId}
     */
    String WORKFLOW_NODE_LIST = UNIFORM_PREFIX + "workflow_node_list:{}";

    /**
     * 工作流连线列表
     * 完整key: data-gateway:workflow_edge_list:{workflowId}
     */
    String WORKFLOW_EDGE_LIST = UNIFORM_PREFIX + "workflow_edge_list:{}";

    /**
     * 工作流短期幂等锁
     * 完整key: data-gateway:workflow_idem:{tenantId}:{workflowKey}:{version}:{businessKeyCode}:{businessKeyValue}
     */
    String WORKFLOW_IDEMPOTENT = UNIFORM_PREFIX + "workflow_idem:{}:{}:{}:{}:{}";
}
