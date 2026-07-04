-- ============================================================
-- 文件：master-mysql-post-sync.sql
-- 分支：master  |  数据库：MySQL  |  类型：后置同步
-- 说明：用于主 DML 执行后的历史数据同步，不包含结构变更。
-- 执行顺序：master-mysql-dml.sql 执行完成后，按需单独执行本文件。
-- ============================================================


-- ============================================================
-- 1. 定义请求结构字典同步规则
-- ============================================================

DROP TEMPORARY TABLE IF EXISTS tmp_schema_sync_rule;

CREATE TEMPORARY TABLE tmp_schema_sync_rule (
    data_type varchar(64) NOT NULL COMMENT '数据字典类型',
    data_code varchar(128) NOT NULL COMMENT '最新数据字典编码',
    target_table varchar(64) NOT NULL COMMENT '目标表',
    target_column varchar(64) NOT NULL COMMENT '目标字段',
    keyword1 varchar(128) NOT NULL COMMENT '必选匹配关键词',
    keyword2 varchar(128) NULL COMMENT '可选匹配关键词',
    keyword3 varchar(128) NULL COMMENT '可选匹配关键词'
);

INSERT INTO tmp_schema_sync_rule (data_type, data_code, target_table, target_column, keyword1, keyword2, keyword3) VALUES
-- sys_api.request_data_schema
('requestDataSchema', 'request_schema_dataInfo', 'sys_api', 'request_data_schema', 'dataInfo', NULL, NULL),
('requestDataSchema', 'request_schema_dataList', 'sys_api', 'request_data_schema', 'dataList', NULL, NULL);


-- ============================================================
-- 2. 同步 API 请求结构解析：sys_api.request_data_schema
-- ============================================================

-- 预览待更新数据
SELECT a.id,
       a.tenant_id,
       a.app_id,
       a.model_code,
       r.data_type,
       r.data_code,
       a.request_data_schema AS current_schema,
       d.data_value AS latest_schema
FROM sys_api a
JOIN tmp_schema_sync_rule r
  ON r.target_table = 'sys_api'
 AND r.target_column = 'request_data_schema'
 AND a.request_data_schema LIKE CONCAT('%', r.keyword1, '%')
 AND (r.keyword2 IS NULL OR a.request_data_schema LIKE CONCAT('%', r.keyword2, '%'))
 AND (r.keyword3 IS NULL OR a.request_data_schema LIKE CONCAT('%', r.keyword3, '%'))
JOIN sys_dict d
  ON d.data_type = r.data_type
 AND d.data_code = r.data_code
 AND d.status = 1
 AND d.is_delete = 0
WHERE a.request_data_schema <> d.data_value;

-- 更新为最新字典值
UPDATE sys_api a
JOIN tmp_schema_sync_rule r
  ON r.target_table = 'sys_api'
 AND r.target_column = 'request_data_schema'
 AND a.request_data_schema LIKE CONCAT('%', r.keyword1, '%')
 AND (r.keyword2 IS NULL OR a.request_data_schema LIKE CONCAT('%', r.keyword2, '%'))
 AND (r.keyword3 IS NULL OR a.request_data_schema LIKE CONCAT('%', r.keyword3, '%'))
JOIN sys_dict d
  ON d.data_type = r.data_type
 AND d.data_code = r.data_code
 AND d.status = 1
 AND d.is_delete = 0
SET a.request_data_schema = d.data_value
WHERE a.request_data_schema <> d.data_value;


-- ============================================================
-- 3. 同步任务目标入参规则：sys_transform_task.target_param_rule_schema
-- ============================================================

-- 预览待更新数据
SELECT t.id,
       t.tenant_id,
       t.task_id,
       t.task_name,
       t.target_app_type,
       d.data_type,
       d.data_code,
       t.target_param_rule_schema AS current_schema,
       d.data_value AS latest_schema
FROM sys_transform_task t
JOIN sys_dict d
  ON d.data_type = 'targetParamRuleSchema'
 AND d.data_code = CASE
                       WHEN t.target_app_type = 'financial-service' THEN 'target_request_schema_financial'
                       ELSE 'target_request_schema_normal'
                   END
 AND d.status = 1
 AND d.is_delete = 0
WHERE NOT (t.target_param_rule_schema <=> d.data_value);

-- 更新为最新字典值
UPDATE sys_transform_task t
JOIN sys_dict d
  ON d.data_type = 'targetParamRuleSchema'
 AND d.data_code = CASE
                       WHEN t.target_app_type = 'financial-service' THEN 'target_request_schema_financial'
                       ELSE 'target_request_schema_normal'
                   END
 AND d.status = 1
 AND d.is_delete = 0
SET t.target_param_rule_schema = d.data_value
WHERE NOT (t.target_param_rule_schema <=> d.data_value);
