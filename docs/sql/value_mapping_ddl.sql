-- =====================================================
-- 全局值映射规则 - DDL
-- =====================================================

-- 1. 值映射规则组表
CREATE TABLE IF NOT EXISTS `sys_value_mapping` (
    `id` BIGINT NOT NULL COMMENT '主键ID',
    `tenant_id` VARCHAR(64) DEFAULT NULL COMMENT '租户ID',
    `mapping_name` VARCHAR(128) NOT NULL COMMENT '映射名称',
    `mapping_code` VARCHAR(64) NOT NULL COMMENT '映射编码',
    `description` VARCHAR(256) DEFAULT NULL COMMENT '描述',
    `status` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '状态（0：禁用，1：启用）',
    `created_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `created_at` DATETIME DEFAULT NULL COMMENT '创建时间',
    `updated_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `updated_at` DATETIME DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tenant_code` (`tenant_id`, `mapping_code`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='值映射规则组';

-- 2. 值映射项表
CREATE TABLE IF NOT EXISTS `sys_value_mapping_item` (
    `id` BIGINT NOT NULL COMMENT '主键ID',
    `tenant_id` VARCHAR(64) DEFAULT NULL COMMENT '租户ID',
    `value_mapping_id` BIGINT NOT NULL COMMENT '所属值映射规则ID',
    `source_value` VARCHAR(256) NOT NULL COMMENT '源值',
    `target_value` VARCHAR(256) NOT NULL COMMENT '目标值',
    `sort` INT DEFAULT 0 COMMENT '排序',
    `created_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `created_at` DATETIME DEFAULT NULL COMMENT '创建时间',
    `updated_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `updated_at` DATETIME DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_value_mapping_id` (`value_mapping_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='值映射项';

-- 3. API请求字段定义表新增值映射ID列
ALTER TABLE `sys_api_request_field` ADD COLUMN `value_mapping_id` BIGINT DEFAULT NULL COMMENT '值映射规则ID' AFTER `description`;

-- 4. API响应字段定义表新增值映射ID列（如需响应值映射）
-- ALTER TABLE `sys_api_response_field` ADD COLUMN `value_mapping_id` BIGINT DEFAULT NULL COMMENT '值映射规则ID' AFTER `description`;
