-- ============================================================
-- 文件：feature-api-rule-role-refactor-mysql-dml.sql
-- 分支：feature/api-rule-role-refactor  |  数据库：MySQL  |  类型：DML
-- 说明：API 规则字段职责拆分历史数据回填与校验
-- 命名规则：{分支名}-{数据库类型}-{ddl|dml}.sql
-- ============================================================
--
-- 执行前置：
--   1. 已完成 sys_api、sys_transform_task、sys_api_request_field、sys_api_response_field、
--      sys_field_mapping、sys_data_mapping 备份。
--   2. 已执行 feature-api-rule-role-refactor-mysql-ddl.sql 的 Part 1。
--   3. 已确认 sys_api(tenant_id, app_id, model_code) 无重复数据。
--   4. 已确认历史任务均可匹配源/目标 API。
--   5. 已确认目标 API 旧 request_structure_definition 非空白。
-- ============================================================


-- ============================================================
-- 1. 迁移前阻塞校验（任一 SQL 有结果时停止迁移）
-- ============================================================

-- 同一租户下应用 + 模型必须唯一。
select tenant_id, app_id, model_code, count(*) as cnt
from sys_api
group by tenant_id, app_id, model_code
having count(*) > 1;

-- 任务源 API 必须可匹配。
select t.id, t.task_id, t.source_app_id, t.source_model_code
from sys_transform_task t
left join sys_api a
  on a.tenant_id = t.tenant_id
 and a.app_id = t.source_app_id
 and a.model_code = t.source_model_code
where a.id is null;

-- 任务目标 API 必须可匹配。
select t.id, t.task_id, t.target_app_id, t.target_model_code
from sys_transform_task t
left join sys_api a
  on a.tenant_id = t.tenant_id
 and a.app_id = t.target_app_id
 and a.model_code = t.target_model_code
where a.id is null;

-- 目标 API 旧请求结构定义必须完整，用于回填任务侧目标入参规则。
select t.id as task_pk,
       t.task_id,
       t.target_app_id,
       t.target_model_code,
       a.id as target_api_id
from sys_transform_task t
join sys_api a
  on a.tenant_id = t.tenant_id
 and a.app_id = t.target_app_id
 and a.model_code = t.target_model_code
where a.request_structure_definition is null
   or trim(a.request_structure_definition) = '';


-- ============================================================
-- 2. 历史数据回填
-- ============================================================

update sys_api
set request_data_source_schema = request_data_definition
where request_data_source_schema is null;

update sys_api
set response_result_rule_schema = response_structure_definition
where response_result_rule_schema is null;

-- 被历史任务作为目标引用的 API，迁移为 TARGET。
update sys_api a
set api_role = 'TARGET'
where exists (
    select 1
    from sys_transform_task t
    where t.tenant_id = a.tenant_id
      and t.target_app_id = a.app_id
      and t.target_model_code = a.model_code
);

-- 其余 API（含未被任务引用的 API），一律迁移为 SOURCE。
update sys_api
set api_role = 'SOURCE'
where api_role is null;

update sys_transform_task t
join sys_api s
  on s.app_id = t.source_app_id
 and s.model_code = t.source_model_code
 and s.tenant_id = t.tenant_id
set t.source_api_id = s.id
where t.source_api_id is null;

update sys_transform_task t
join sys_api a
  on a.app_id = t.target_app_id
 and a.model_code = t.target_model_code
 and a.tenant_id = t.tenant_id
set t.target_api_id = a.id
where t.target_api_id is null;

update sys_transform_task t
join sys_api a
  on a.app_id = t.target_app_id
 and a.model_code = t.target_model_code
 and a.tenant_id = t.tenant_id
set t.target_param_rule_schema = a.request_structure_definition
where t.target_param_rule_schema is null;

-- 角色归属字段归一化：SOURCE 不保留响应侧配置，TARGET 不保留请求侧配置。
update sys_api
set response_is_encrypted = 0,
    response_result_rule_schema = null,
    response_example = null
where api_role = 'SOURCE';

update sys_api
set request_is_encrypted = 0,
    request_data_source_schema = null,
    request_example = null
where api_role = 'TARGET';


-- ============================================================
-- 3. 字典数据补齐
-- ============================================================

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202607010001, 'business', 'apiRole', '接口角色', '接口用途角色：SOURCE-源接口，TARGET-目标接口', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM sys_dict_group WHERE code = 'apiRole' AND is_delete = 0
);

INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202607010002, '0', 'apiRole', 'SOURCE', '源接口', 'SOURCE', 1, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM sys_dict WHERE data_type = 'apiRole' AND data_value = 'SOURCE' AND is_delete = 0
);

INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202607010003, '0', 'apiRole', 'TARGET', '目标接口', 'TARGET', 2, 1, 0, NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM sys_dict WHERE data_type = 'apiRole' AND data_value = 'TARGET' AND is_delete = 0
);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202607010004, 'business', 'requestDataSourceSchema', '请求数据来源', '源接口请求数据来源规则', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM sys_dict_group WHERE code = 'requestDataSourceSchema' AND is_delete = 0
);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202607010005, 'business', 'responseResultRuleSchema', '响应结果规则', '目标接口响应结果解析规则', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM sys_dict_group WHERE code = 'responseResultRuleSchema' AND is_delete = 0
);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202607010006, 'business', 'targetParamRuleSchema', '目标入参规则', '任务调用目标接口时的入参组装规则', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM sys_dict_group WHERE code = 'targetParamRuleSchema' AND is_delete = 0
);

INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202607011000 + old_dict.rn,
       '0',
       'requestDataSourceSchema',
       old_dict.data_code,
       old_dict.data_name,
       old_dict.data_value,
       old_dict.sort,
       old_dict.status,
       old_dict.is_delete,
       NOW(),
       NOW()
from (
    select ordered_dict.*, @request_data_source_schema_rn := @request_data_source_schema_rn + 1 as rn
    from (
        select d.*
        from sys_dict d
        where d.data_type = 'requestDataDefinition'
          and d.is_delete = 0
        order by d.id
    ) ordered_dict
    cross join (select @request_data_source_schema_rn := 0) vars
) old_dict
WHERE NOT EXISTS (
    SELECT 1 FROM sys_dict n
    WHERE n.data_type = 'requestDataSourceSchema'
      AND n.data_value = old_dict.data_value
      AND n.is_delete = 0
);

INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202607012000 + old_dict.rn,
       '0',
       'responseResultRuleSchema',
       old_dict.data_code,
       old_dict.data_name,
       old_dict.data_value,
       old_dict.sort,
       old_dict.status,
       old_dict.is_delete,
       NOW(),
       NOW()
from (
    select ordered_dict.*, @response_result_rule_schema_rn := @response_result_rule_schema_rn + 1 as rn
    from (
        select d.*
        from sys_dict d
        where d.data_type = 'responseStructureDefinition'
          and d.is_delete = 0
        order by d.id
    ) ordered_dict
    cross join (select @response_result_rule_schema_rn := 0) vars
) old_dict
WHERE NOT EXISTS (
    SELECT 1 FROM sys_dict n
    WHERE n.data_type = 'responseResultRuleSchema'
      AND n.data_value = old_dict.data_value
      AND n.is_delete = 0
);

INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202607013000 + old_dict.rn,
       '0',
       'targetParamRuleSchema',
       old_dict.data_code,
       old_dict.data_name,
       old_dict.data_value,
       old_dict.sort,
       old_dict.status,
       old_dict.is_delete,
       NOW(),
       NOW()
from (
    select ordered_dict.*, @target_param_rule_schema_rn := @target_param_rule_schema_rn + 1 as rn
    from (
        select d.*
        from sys_dict d
        where d.data_type = 'requestStructureDefinition'
          and d.is_delete = 0
        order by d.id
    ) ordered_dict
    cross join (select @target_param_rule_schema_rn := 0) vars
) old_dict
WHERE NOT EXISTS (
    SELECT 1 FROM sys_dict n
    WHERE n.data_type = 'targetParamRuleSchema'
      AND n.data_value = old_dict.data_value
      AND n.is_delete = 0
);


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
