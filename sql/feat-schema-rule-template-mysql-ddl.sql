-- 结构规则模板。仅在本地网关库核对基线后执行，先建表，再生成代码，最后执行迁移。
-- 执行前应依次得到 0、0、104，最后一项只有一组且数量为 104。若有偏差，停止执行并核对差异。
-- -- 源资源请求结构为空
-- SELECT COUNT(*) AS cnt FROM sys_api
--  WHERE api_role = 'SOURCE' AND (request_data_schema IS NULL OR request_data_schema = '');
-- -- 目标资源响应模型解析为空
-- SELECT COUNT(*) AS cnt FROM sys_api
--  WHERE api_role = 'TARGET' AND (response_result_schema IS NULL OR response_result_schema = '');
-- -- 归不进任何旧字典模板的目标资源响应模型配置
-- SELECT COUNT(*) AS cnt FROM sys_api a
--  WHERE a.api_role = 'TARGET' AND a.response_result_schema IS NOT NULL AND a.response_result_schema <> ''
--    AND CAST(a.response_result_schema AS JSON) NOT IN (
--         SELECT CAST(data_value AS JSON) FROM sys_dict
--          WHERE data_type = 'responseResultSchema' AND data_value IS NOT NULL);
-- -- 上一条的写法分布，去重后应只有 1 行
-- SELECT COUNT(*) AS cnt, a.response_result_schema FROM sys_api a
--  WHERE a.api_role = 'TARGET' AND a.response_result_schema IS NOT NULL AND a.response_result_schema <> ''
--    AND CAST(a.response_result_schema AS JSON) NOT IN (
--         SELECT CAST(data_value AS JSON) FROM sys_dict
--          WHERE data_type = 'responseResultSchema' AND data_value IS NOT NULL)
--  GROUP BY a.response_result_schema;

CREATE TABLE IF NOT EXISTS `sys_schema_rule_template` (
  `id`                   bigint       NOT NULL COMMENT '主键ID',
  `template_code`        varchar(64)  NOT NULL COMMENT '模板编码：KIND.SUBTYPE.BIZ，全局唯一',
  `template_name`        varchar(128) NOT NULL COMMENT '模板名称，全局唯一',
  `schema_kind`          varchar(32)  NOT NULL COMMENT '骨架：REQUEST_DATA、RESPONSE_RESULT、RESPONSE_DATA、TARGET_PARAM_RULE，共 4 条',
  `skeleton_type`        varchar(32)  NOT NULL COMMENT '模板类型，由服务端骨架声明，共 7 种',
  `vendor_name`          varchar(64)  DEFAULT NULL COMMENT '规约方名称，由配置人员直接填写；空表示通用',
  `applicable_roles`     varchar(32)  DEFAULT NULL COMMENT '适用资源角色，逗号分隔：SOURCE,TARGET；空表示不限',
  `applicable_rpc_types` varchar(64)  DEFAULT NULL COMMENT '适用资源形式，逗号分隔：http；空表示不限',
  `skeleton_config`      text         NOT NULL COMMENT '槽位取值',
  `definition`           text         NOT NULL COMMENT '按骨架渲染出的结构规则 JSON，只读派生',
  `definition_hash`      char(64)     NOT NULL COMMENT 'definition 的 SHA-256',
  `derived_from_code`    varchar(64)  DEFAULT NULL COMMENT '复制来源的模板编码',
  `builtin`              tinyint(1)   NOT NULL DEFAULT 0 COMMENT '内置模板：1 不可编辑、不可停用',
  `version`              int          NOT NULL DEFAULT 1 COMMENT '版本号，每次修改加一，仅用于展示',
  `sort`                 int          DEFAULT 0 COMMENT '排序',
  `status`               tinyint(1)   NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  `remark`               varchar(500) DEFAULT NULL COMMENT '备注',
  `created_by`           varchar(64)  DEFAULT NULL COMMENT '创建人',
  `created_at`           datetime     DEFAULT NULL COMMENT '创建时间',
  `updated_by`           varchar(64)  DEFAULT NULL COMMENT '更新人',
  `updated_at`           datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_template_code` (`template_code`),
  UNIQUE KEY `uk_template_name` (`template_name`),
  KEY `idx_kind_status` (`schema_kind`, `status`),
  KEY `idx_vendor_name` (`vendor_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='结构规则模板';

SET @schema_rule_ddl = IF(EXISTS (
  SELECT 1 FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'sys_api' AND column_name = 'request_data_schema_template_id'
), 'SELECT 1',
  'ALTER TABLE `sys_api` ADD COLUMN `request_data_schema_template_id`   bigint DEFAULT NULL COMMENT ''请求结构模板ID'' AFTER `request_data_schema`');
PREPARE schema_rule_stmt FROM @schema_rule_ddl;
EXECUTE schema_rule_stmt;
DEALLOCATE PREPARE schema_rule_stmt;

SET @schema_rule_ddl = IF(EXISTS (
  SELECT 1 FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'sys_api' AND column_name = 'response_result_schema_template_id'
), 'SELECT 1',
  'ALTER TABLE `sys_api` ADD COLUMN `response_result_schema_template_id` bigint DEFAULT NULL COMMENT ''响应模型模板ID'' AFTER `response_result_schema`');
PREPARE schema_rule_stmt FROM @schema_rule_ddl;
EXECUTE schema_rule_stmt;
DEALLOCATE PREPARE schema_rule_stmt;

SET @schema_rule_ddl = IF(EXISTS (
  SELECT 1 FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'sys_api' AND column_name = 'response_data_schema_template_id'
), 'SELECT 1',
  'ALTER TABLE `sys_api` ADD COLUMN `response_data_schema_template_id`   bigint DEFAULT NULL COMMENT ''响应结构模板ID'' AFTER `response_data_schema`');
PREPARE schema_rule_stmt FROM @schema_rule_ddl;
EXECUTE schema_rule_stmt;
DEALLOCATE PREPARE schema_rule_stmt;

SET @schema_rule_ddl = IF(EXISTS (
  SELECT 1 FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'sys_transform_task' AND column_name = 'target_param_rule_template_id'
), 'SELECT 1',
  'ALTER TABLE `sys_transform_task` ADD COLUMN `target_param_rule_template_id` bigint DEFAULT NULL COMMENT ''目标入参规则模板ID'' AFTER `target_param_rule_schema`');
PREPARE schema_rule_stmt FROM @schema_rule_ddl;
EXECUTE schema_rule_stmt;
DEALLOCATE PREPARE schema_rule_stmt;

-- 预期模板表含 21 列，既有表共新增 4 列。
DESC `sys_schema_rule_template`;
SELECT table_name, column_name, column_type, is_nullable FROM information_schema.columns
 WHERE table_schema = DATABASE() AND (table_name, column_name) IN (
   ('sys_api', 'request_data_schema_template_id'),
   ('sys_api', 'response_result_schema_template_id'),
   ('sys_api', 'response_data_schema_template_id'),
   ('sys_transform_task', 'target_param_rule_template_id')
 ) ORDER BY table_name, ordinal_position;
-- 回退时恢复旧版管理端与字典状态，保留可空来源列及模板表，不删除数据。
