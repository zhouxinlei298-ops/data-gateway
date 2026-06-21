CREATE TABLE IF NOT EXISTS `sys_workflow_definition` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `tenant_id` varchar(64) DEFAULT NULL COMMENT '租户ID',
  `workflow_key` varchar(128) NOT NULL COMMENT '工作流唯一标识',
  `workflow_name` varchar(255) NOT NULL COMMENT '工作流名称',
  `biz_type` varchar(64) DEFAULT NULL COMMENT '业务类型',
  `version` int NOT NULL DEFAULT 1 COMMENT '工作流版本',
  `orchestration_enabled` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否启用编排连线',
  `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '状态：0-禁用，1-启用',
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

INSERT INTO `sys_dict_group` (`id`, `type`, `code`, `name`, `describe_`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190003, 'business', 'workflowTriggerType', '工作流触发类型', '工作流触发规则支持的触发类型', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_group` WHERE `code` = 'workflowTriggerType' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190004, '0', 'workflowTriggerType', 'API_MODEL', 'API模型', 'API_MODEL', 1, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowTriggerType' AND `data_value` = 'API_MODEL' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190005, '0', 'workflowTriggerType', 'EVENT', '事件', 'EVENT', 2, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowTriggerType' AND `data_value` = 'EVENT' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190006, '0', 'workflowTriggerType', 'MANUAL', '手动', 'MANUAL', 3, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowTriggerType' AND `data_value` = 'MANUAL' AND `is_delete` = 0);

INSERT INTO `sys_dict_group` (`id`, `type`, `code`, `name`, `describe_`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190007, 'business', 'workflowNodeType', '工作流节点类型', '工作流节点定义支持的节点类型', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_group` WHERE `code` = 'workflowNodeType' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190008, '0', 'workflowNodeType', 'START', '开始', 'START', 1, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowNodeType' AND `data_value` = 'START' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190009, '0', 'workflowNodeType', 'TASK', '任务', 'TASK', 2, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowNodeType' AND `data_value` = 'TASK' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190010, '0', 'workflowNodeType', 'GATEWAY', '网关', 'GATEWAY', 3, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowNodeType' AND `data_value` = 'GATEWAY' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190011, '0', 'workflowNodeType', 'END', '结束', 'END', 4, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowNodeType' AND `data_value` = 'END' AND `is_delete` = 0);

INSERT INTO `sys_dict_group` (`id`, `type`, `code`, `name`, `describe_`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190012, 'business', 'workflowRunMode', '工作流运行模式', '工作流节点运行模式', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_group` WHERE `code` = 'workflowRunMode' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190013, '0', 'workflowRunMode', 'SYNC', '同步', 'SYNC', 1, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowRunMode' AND `data_value` = 'SYNC' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190014, '0', 'workflowRunMode', 'ASYNC', '异步', 'ASYNC', 2, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowRunMode' AND `data_value` = 'ASYNC' AND `is_delete` = 0);

INSERT INTO `sys_dict_group` (`id`, `type`, `code`, `name`, `describe_`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190015, 'business', 'workflowFailStrategy', '工作流失败策略', '工作流节点失败后的推进策略', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_group` WHERE `code` = 'workflowFailStrategy' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190016, '0', 'workflowFailStrategy', 'STOP', '停止', 'STOP', 1, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowFailStrategy' AND `data_value` = 'STOP' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190017, '0', 'workflowFailStrategy', 'CONTINUE', '继续', 'CONTINUE', 2, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowFailStrategy' AND `data_value` = 'CONTINUE' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190018, '0', 'workflowFailStrategy', 'COMPENSATE', '补偿', 'COMPENSATE', 3, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowFailStrategy' AND `data_value` = 'COMPENSATE' AND `is_delete` = 0);

INSERT INTO `sys_dict_group` (`id`, `type`, `code`, `name`, `describe_`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190019, 'business', 'workflowContextFieldType', '工作流上下文字段类型', '工作流上下文字段的数据类型', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_group` WHERE `code` = 'workflowContextFieldType' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190020, '0', 'workflowContextFieldType', 'STRING', '字符串', 'STRING', 1, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowContextFieldType' AND `data_value` = 'STRING' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190021, '0', 'workflowContextFieldType', 'NUMBER', '数字', 'NUMBER', 2, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowContextFieldType' AND `data_value` = 'NUMBER' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190022, '0', 'workflowContextFieldType', 'BOOLEAN', '布尔', 'BOOLEAN', 3, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowContextFieldType' AND `data_value` = 'BOOLEAN' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190023, '0', 'workflowContextFieldType', 'OBJECT', '对象', 'OBJECT', 4, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowContextFieldType' AND `data_value` = 'OBJECT' AND `is_delete` = 0);

INSERT INTO `sys_dict_group` (`id`, `type`, `code`, `name`, `describe_`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190024, 'business', 'workflowExtractSource', '工作流上下文提取来源', '工作流上下文字段提取来源', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_group` WHERE `code` = 'workflowExtractSource' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190025, '0', 'workflowExtractSource', 'SCHEMA_BODY', '映射后请求体', 'SCHEMA_BODY', 1, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowExtractSource' AND `data_value` = 'SCHEMA_BODY' AND `is_delete` = 0);

INSERT INTO `sys_dict_group` (`id`, `type`, `code`, `name`, `describe_`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190026, 'business', 'workflowInstanceStatus', '工作流实例状态', '工作流实例运行状态', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_group` WHERE `code` = 'workflowInstanceStatus' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190027, '0', 'workflowInstanceStatus', 'RUNNING', '运行中', 'RUNNING', 1, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowInstanceStatus' AND `data_value` = 'RUNNING' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190028, '0', 'workflowInstanceStatus', 'SUCCESS', '成功', 'SUCCESS', 2, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowInstanceStatus' AND `data_value` = 'SUCCESS' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190029, '0', 'workflowInstanceStatus', 'FAILED', '失败', 'FAILED', 3, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowInstanceStatus' AND `data_value` = 'FAILED' AND `is_delete` = 0);

INSERT INTO `sys_dict_group` (`id`, `type`, `code`, `name`, `describe_`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190030, 'business', 'workflowNodeInstanceStatus', '工作流节点实例状态', '工作流节点实例运行状态', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_group` WHERE `code` = 'workflowNodeInstanceStatus' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190031, '0', 'workflowNodeInstanceStatus', 'WAITING', '等待依赖', 'WAITING', 1, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowNodeInstanceStatus' AND `data_value` = 'WAITING' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190032, '0', 'workflowNodeInstanceStatus', 'READY', '待执行', 'READY', 2, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowNodeInstanceStatus' AND `data_value` = 'READY' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190033, '0', 'workflowNodeInstanceStatus', 'RUNNING', '运行中', 'RUNNING', 3, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowNodeInstanceStatus' AND `data_value` = 'RUNNING' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190034, '0', 'workflowNodeInstanceStatus', 'SUCCESS', '成功', 'SUCCESS', 4, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowNodeInstanceStatus' AND `data_value` = 'SUCCESS' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190035, '0', 'workflowNodeInstanceStatus', 'FAILED', '失败', 'FAILED', 5, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowNodeInstanceStatus' AND `data_value` = 'FAILED' AND `is_delete` = 0);
INSERT INTO `sys_dict` (`id`, `parent_id`, `data_type`, `data_code`, `data_name`, `data_value`, `sort`, `status`, `is_delete`, `created_at`, `updated_at`)
SELECT 202606190036, '0', 'workflowNodeInstanceStatus', 'SKIPPED', '已跳过', 'SKIPPED', 6, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `data_type` = 'workflowNodeInstanceStatus' AND `data_value` = 'SKIPPED' AND `is_delete` = 0);

CREATE TABLE IF NOT EXISTS `sys_workflow_trigger` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `tenant_id` varchar(64) DEFAULT NULL COMMENT '租户ID',
  `workflow_id` bigint NOT NULL COMMENT '工作流ID',
  `trigger_type` varchar(32) NOT NULL COMMENT '触发类型：API_MODEL/EVENT/MANUAL',
  `start_model_code` varchar(128) DEFAULT NULL COMMENT '开始节点模型编码',
  `trigger_node_key` varchar(128) NOT NULL COMMENT '开始节点编码',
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
  UNIQUE KEY `uk_workflow_trigger_workflow` (`tenant_id`, `workflow_id`),
  KEY `idx_workflow_trigger_start_model` (`tenant_id`, `start_model_code`, `status`),
  KEY `idx_workflow_trigger_api_model` (`tenant_id`, `start_model_code`, `trigger_type`, `status`)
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
  `is_required` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否必填',
  `searchable` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否可搜索',
  `is_sensitive` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否敏感字段',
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
  `source_model_code` varchar(128) DEFAULT NULL COMMENT '源API模型编码',
  `source_model_name` varchar(255) DEFAULT NULL COMMENT '源API模型名称',
  `run_mode` varchar(32) DEFAULT 'SYNC' COMMENT '运行模式：SYNC/ASYNC',
  `retry_policy` text DEFAULT NULL COMMENT '重试策略JSON',
  `timeout_seconds` int DEFAULT NULL COMMENT '超时时间，单位秒',
  `fail_strategy` varchar(32) DEFAULT 'STOP' COMMENT '失败策略：STOP/CONTINUE/COMPENSATE',
  `sort` int NOT NULL DEFAULT 0 COMMENT '排序',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  `created_at` datetime DEFAULT NULL COMMENT '创建时间',
  `updated_at` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_workflow_node_key` (`workflow_id`, `node_key`),
  KEY `idx_workflow_node_workflow` (`tenant_id`, `workflow_id`, `status`),
  KEY `idx_workflow_node_model` (`tenant_id`, `source_model_code`, `status`)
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
