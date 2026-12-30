package org.apollo.data.gateway.domain.model.vo.mapping;

/**
 * 引用某个结构规则模板的资源或任务。标识统一用字符串，避免前端丢失长整型精度。
 *
 * @param id       资源或任务主键
 * @param name     显示名称
 * @param code     业务编码
 * @param tenantId 所属租户
 * @param group    引用分组：SOURCE、TARGET 或 TASK
 * @param appName  所属应用名称
 * @param status   是否启用
 */
public record SchemaRuleReferenceVO(String id, String name, String code, String tenantId, String group,
                                   String appName, Boolean status) {
}
