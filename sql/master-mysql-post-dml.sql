-- ============================================================
-- 文件：master-mysql-post-dml.sql
-- 分支：master  |  数据库：MySQL  |  类型：后置 DML / 清理
-- 说明：DML 执行后的完整性校验与历史字段清理。
-- 注意：本文件必须在 master-mysql-dml.sql 执行并确认业务验证通过后再执行；清理部分包含 DDL 删列语句。
-- 执行顺序：1. master-mysql-ddl.sql -> 2. master-mysql-dml.sql -> 3. master-mysql-post-dml.sql
-- ============================================================


-- ============================================================
-- 1. API 规则角色重构迁移后完整性校验（任一 SQL 有结果时停止发布并人工修复）
-- 来源：feature-api-rule-role-refactor-mysql-dml.sql

-- ============================================================
-- 4. 迁移后完整性校验（任一 SQL 有结果时停止发布并人工修复）
-- ============================================================

select id, tenant_id, app_id, model_code
from sys_api
where api_role is null;

select id, task_id
from sys_transform_task
where source_api_id is null
   or target_api_id is null;

select id, app_id, model_code
from sys_api
where api_role = 'SOURCE'
  and (request_data_source_schema is null or trim(request_data_source_schema) = '');

select id, app_id, model_code
from sys_api
where api_role = 'TARGET'
  and (response_result_rule_schema is null or trim(response_result_rule_schema) = '');

select id, task_id
from sys_transform_task
where target_param_rule_schema is null
   or trim(target_param_rule_schema) = '';

select id, app_id, model_code
from sys_api
where api_role = 'SOURCE'
  and (response_is_encrypted = 1
       or response_result_rule_schema is not null
       or (response_example is not null and trim(response_example) <> ''));

select id, app_id, model_code
from sys_api
where api_role = 'TARGET'
  and (request_is_encrypted = 1
       or request_data_source_schema is not null
       or (request_example is not null and trim(request_example) <> ''));


-- ============================================================
-- 2. 字段映射历史列清理（确认数据迁移完成后执行）
-- 来源：feat-basic-mapping-mysql-dml.sql

-- 故在数据迁移完成后，从 API 字段定义表移除该列。
ALTER TABLE sys_api_request_field
DROP COLUMN value_mapping_id;

-- ============================================================
-- 3. API 规则角色重构历史列清理（应用发布并验证通过后执行）
-- 来源：feature-api-rule-role-refactor-mysql-ddl.sql Part 2

-- ============================================================
-- Part 2：删除旧列（应用发布并验证通过后执行）
-- ============================================================

ALTER TABLE sys_api
    DROP COLUMN request_data_definition,
    DROP COLUMN request_structure_definition,
    DROP COLUMN response_structure_definition;
