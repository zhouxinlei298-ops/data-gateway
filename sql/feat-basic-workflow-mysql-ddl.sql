CREATE TABLE IF NOT EXISTS `sys_workflow_definition` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `tenant_id` varchar(64) DEFAULT NULL COMMENT '租户ID',
  `workflow_key` varchar(128) NOT NULL COMMENT '工作流唯一标识',
  `workflow_name` varchar(255) NOT NULL COMMENT '工作流名称',
  `biz_type` varchar(64) DEFAULT NULL COMMENT '业务类型',
  `version` int NOT NULL DEFAULT 1 COMMENT '工作流版本',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  `created_at` datetime DEFAULT NULL COMMENT '创建时间',
  `updated_at` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_workflow_definition_tenant_key` (`tenant_id`, `workflow_key`, `version`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用工作流定义';

INSERT INTO `sys_dict_group` (`id`, `type`, `code`, `name`, `describe_`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190001, 'business', 'workflowBizType', '工作流业务类型', '工作流定义可选择的业务类型', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM `sys_dict_group` WHERE `code` = 'workflowBizType' AND `is_delete` = 0
);

INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190002, '0', 'workflowBizType', 'PROJECT', '项目', 'PROJECT', 1, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowBizType' AND `data_value` = 'PROJECT' AND `is_delete` = 0
);

CREATE TABLE IF NOT EXISTS `sys_workflow_trigger` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `tenant_id` varchar(64) DEFAULT NULL COMMENT '租户ID',
  `workflow_id` bigint NOT NULL COMMENT '工作流ID',
  `trigger_type` varchar(32) NOT NULL COMMENT '触发类型：API_MODEL/EVENT/MANUAL',
  `source_app_id` varchar(128) DEFAULT NULL COMMENT '源应用ID',
  `source_model_code` varchar(128) DEFAULT NULL COMMENT '源模型编码',
  `trigger_node_key` varchar(128) NOT NULL COMMENT '触发节点编码',
  `business_key_code` varchar(64) NOT NULL COMMENT '业务标识编码',
  `business_key_name` varchar(128) NOT NULL COMMENT '业务标识名称',
  `business_key_expr` varchar(255) NOT NULL COMMENT '业务标识取值表达式',
  `business_name_expr` varchar(255) DEFAULT NULL COMMENT '业务对象名称取值表达式',
  `match_condition` text DEFAULT NULL COMMENT '匹配条件',
  `priority` int NOT NULL DEFAULT 0 COMMENT '优先级',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  `created_at` datetime DEFAULT NULL COMMENT '创建时间',
  `updated_at` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_workflow_trigger_api_model` (`tenant_id`, `source_app_id`, `source_model_code`, `trigger_type`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流触发规则';

CREATE TABLE IF NOT EXISTS `sys_workflow_context_field` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `tenant_id` varchar(64) DEFAULT NULL COMMENT '租户ID',
  `workflow_id` bigint NOT NULL COMMENT '工作流ID',
  `field_key` varchar(128) NOT NULL COMMENT '字段编码',
  `field_name` varchar(128) NOT NULL COMMENT '字段名称',
  `field_type` varchar(32) DEFAULT 'STRING' COMMENT '字段类型',
  `source_expr` varchar(255) NOT NULL COMMENT '取值表达式',
  `extract_source` varchar(32) NOT NULL DEFAULT 'SCHEMA_BODY' COMMENT '提取来源',
  `required` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否必填',
  `searchable` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否可搜索',
  `sensitive` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否敏感字段',
  `default_value` varchar(512) DEFAULT NULL COMMENT '默认值',
  `sort` int NOT NULL DEFAULT 0 COMMENT '排序',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  `created_at` datetime DEFAULT NULL COMMENT '创建时间',
  `updated_at` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_workflow_context_field_workflow` (`tenant_id`, `workflow_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流上下文字段定义';

CREATE TABLE IF NOT EXISTS `sys_workflow_node` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `tenant_id` varchar(64) DEFAULT NULL COMMENT '租户ID',
  `workflow_id` bigint NOT NULL COMMENT '工作流ID',
  `node_key` varchar(128) NOT NULL COMMENT '节点编码',
  `node_name` varchar(255) NOT NULL COMMENT '节点名称',
  `node_type` varchar(32) NOT NULL COMMENT '节点类型：START/TASK/GATEWAY/END',
  `task_id` varchar(128) DEFAULT NULL COMMENT '转换任务ID',
  `run_mode` varchar(32) DEFAULT 'SYNC' COMMENT '运行模式：SYNC/ASYNC',
  `retry_policy` text DEFAULT NULL COMMENT '重试策略JSON',
  `input_mappings` text DEFAULT NULL COMMENT '节点输入映射JSON',
  `timeout_seconds` int DEFAULT NULL COMMENT '超时时间，单位秒',
  `fail_strategy` varchar(32) DEFAULT 'STOP' COMMENT '失败策略：STOP/CONTINUE/COMPENSATE',
  `sort` int NOT NULL DEFAULT 0 COMMENT '排序',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  `created_at` datetime DEFAULT NULL COMMENT '创建时间',
  `updated_at` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_workflow_node_key` (`workflow_id`, `node_key`),
  KEY `idx_workflow_node_workflow` (`tenant_id`, `workflow_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流节点定义';

CREATE TABLE IF NOT EXISTS `sys_workflow_edge` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `tenant_id` varchar(64) DEFAULT NULL COMMENT '租户ID',
  `workflow_id` bigint NOT NULL COMMENT '工作流ID',
  `from_node_key` varchar(128) NOT NULL COMMENT '起始节点编码',
  `to_node_key` varchar(128) NOT NULL COMMENT '目标节点编码',
  `condition_expr` varchar(512) DEFAULT NULL COMMENT '条件表达式',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  `created_at` datetime DEFAULT NULL COMMENT '创建时间',
  `updated_at` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_workflow_edge_workflow` (`tenant_id`, `workflow_id`, `status`),
  KEY `idx_workflow_edge_from` (`workflow_id`, `from_node_key`),
  KEY `idx_workflow_edge_to` (`workflow_id`, `to_node_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流节点连线定义';
