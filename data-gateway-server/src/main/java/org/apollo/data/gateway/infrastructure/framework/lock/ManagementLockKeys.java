package org.apollo.data.gateway.infrastructure.framework.lock;

/**
 * 管理面写并发分布式锁键常量与构建方法。
 *
 * <p>锁键分层：global（全局资源）/ tenant（租户资源）/ workflow（全局工作流）/
 * workflow-node（工作流子表）/ task-instance（任务实例执行）。</p>
 *
 * <p>模型为全局资源（sys_model 无 tenant_id），全部写路径共用 {@link #MODEL} 全局锁；
 * 工作流为全局资源（sys_workflow_definition 无 tenant_id），workflowKey 锁不带租户。</p>
 *
 * @author zhouxinlei
 * @since 2026-12-19
 */
public final class ManagementLockKeys {

    /**
     * 模型全局写锁键：模型无租户维度，save/update/delete/import 共用一把全局锁。
     */
    public static final String MODEL = "global:model";

    /**
     * 结构规则模板全局写锁键：模板表无租户维度，全部写路径共用一把全局锁。
     */
    public static final String SCHEMA_RULE_TEMPLATE = "global:schema-rule-template";

    /**
     * 映射规则模板全局写锁键：模板表无租户维度，全部写路径共用一把全局锁。
     */
    public static final String MAPPING_RULE_TEMPLATE = "global:mapping-rule-template";

    private ManagementLockKeys() {
    }

    /**
     * 租户应用写锁键。
     *
     * @param tenantId 租户 ID
     * @return tenant:{tenantId}:application
     */
    public static String applicationKey(String tenantId) {
        return "tenant:" + tenantId + ":application";
    }

    /**
     * 租户接口写锁键。
     *
     * @param tenantId 租户 ID
     * @return tenant:{tenantId}:api
     */
    public static String apiKey(String tenantId) {
        return "tenant:" + tenantId + ":api";
    }

    /**
     * 租户转换任务写锁键。
     *
     * @param tenantId 租户 ID
     * @return tenant:{tenantId}:transform-task
     */
    public static String transformTaskKey(String tenantId) {
        return "tenant:" + tenantId + ":transform-task";
    }

    /**
     * 工作流全局写锁键：工作流为全局资源，锁键不带租户。
     *
     * @param workflowKey 工作流业务键
     * @return workflow:{workflowKey}
     */
    public static String workflowKey(String workflowKey) {
        return "workflow:" + workflowKey;
    }

    /**
     * 工作流子表写锁键。
     *
     * @param workflowId 工作流 ID
     * @return workflow-node:{workflowId}
     */
    public static String workflowNodeKey(Long workflowId) {
        return "workflow-node:" + workflowId;
    }

    /**
     * 任务实例执行锁键。
     *
     * @param tenantId   租户 ID
     * @param instanceId 任务实例 ID
     * @return task-instance:{tenantId}:{instanceId}
     */
    public static String taskInstanceKey(String tenantId, Long instanceId) {
        return "task-instance:" + tenantId + ":" + instanceId;
    }
}
