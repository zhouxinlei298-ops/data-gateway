-- ============================================================
-- 文件：master-mysql-dml.sql
-- 分支：master  |  数据库：MySQL  |  类型：DML
-- 说明：统一 DML 脚本，合并数据初始化、历史数据回填、字段值归一化。
-- 执行顺序：1. master-mysql-ddl.sql -> 2. master-mysql-dml.sql -> 3. master-mysql-post-dml.sql
-- ============================================================


-- ============================================================
-- 1. 字段映射与映射规则/模板数据迁移
-- 来源：feat-basic-mapping-mysql-dml.sql（不包含后置删列）

-- ============================================================
-- 来源：2026-06-10-field-mapping-mode.sql
-- ============================================================

-- 1) 为存量数据填充默认取值模式
UPDATE sys_field_mapping
SET mapping_mode = 'SOURCE_VALUE'
WHERE mapping_mode IS NULL OR mapping_mode = '';

-- 2) 一次性兼容迁移：旧版本 value_mapping_id 曾配置在 sys_api_request_field 上。
--    当前设计中值映射归属于 sys_field_mapping，API 字段定义表不再保存 value_mapping_id。
UPDATE sys_field_mapping fm
    JOIN sys_api_request_field arf ON arf.id = fm.target_field_id
SET fm.value_mapping_id = arf.value_mapping_id,
    fm.mapping_mode = 'VALUE_MAPPING'
WHERE arf.value_mapping_id IS NOT NULL;

-- 3) 兼容迁移：将旧版本 API 字段的 default_value 迁移为字段映射的固定值。
--    若同一字段已存在旧版 value_mapping_id，则以值映射优先，避免被 default_value 覆盖为 STATIC_VALUE。
UPDATE sys_field_mapping fm
    JOIN sys_api_request_field arf ON arf.id = fm.target_field_id
    SET fm.static_value = arf.default_value,
        fm.mapping_mode = 'STATIC_VALUE'
WHERE arf.default_value IS NOT NULL
  AND arf.value_mapping_id IS NULL
  AND fm.value_mapping_id IS NULL;


-- ============================================================
-- 来源：2026-06-11-mapping-rule.sql
-- ============================================================

-- 映射通用规则初始化（默认值 / 条件 / 合成 / 类型转换）
INSERT INTO sys_mapping_rule (id, rule_code, rule_name, rule_type, source_template_id, rule_config, template_params, status, created_by, created_at, updated_by, updated_at)
VALUES
    (10001, 'DEFAULT_STATIC_VALUE', '默认值-静态值', 'DEFAULT', 10001, '{"type":"STATIC","value":"${value}"}', '[{"name":"value","label":"默认值","type":"TEXT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (10002, 'DEFAULT_CONFIG_VALUE', '默认值-配置键', 'DEFAULT', 10002, '{"type":"CONFIG","key":"${key}"}', '[{"name":"key","label":"配置键","type":"TEXT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (10003, 'DEFAULT_EXPRESSION_VALUE', '默认值-表达式', 'DEFAULT', 10003, '{"type":"EXPRESSION","expression":"${expression}"}', '[{"name":"expression","label":"默认值表达式","type":"EXPRESSION","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (20001, 'CONDITION_SOURCE_EQ_VALUE', '条件-源字段等于配置值', 'CONDITION', 20001, '{"leftPath":"${sourceFieldPath}","operator":"EQ","rightValue":"${rightValue}"}', '[{"name":"sourceFieldPath","label":"条件源字段","type":"SOURCE_FIELD_PATH","required":true,"defaultStrategy":"CURRENT_SOURCE_FIELD"},{"name":"rightValue","label":"比较值","type":"TEXT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (20002, 'CONDITION_SOURCE_NOT_EMPTY', '条件-源字段非空', 'CONDITION', 20002, '{"leftPath":"${sourceFieldPath}","operator":"NOT_EMPTY"}', '[{"name":"sourceFieldPath","label":"条件源字段","type":"SOURCE_FIELD_PATH","required":true,"defaultStrategy":"CURRENT_SOURCE_FIELD"}]', 1, 'system', NOW(), 'system', NOW()),
    (20003, 'CONDITION_SOURCE_CONTAINS_VALUE', '条件-源字段包含配置值', 'CONDITION', 20003, '{"leftPath":"${sourceFieldPath}","operator":"CONTAINS","rightValue":"${rightValue}"}', '[{"name":"sourceFieldPath","label":"条件源字段","type":"SOURCE_FIELD_PATH","required":true,"defaultStrategy":"CURRENT_SOURCE_FIELD"},{"name":"rightValue","label":"包含值","type":"TEXT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (20004, 'CONDITION_SOURCE_IN_VALUES', '条件-源字段在候选集合中', 'CONDITION', 20004, '{"leftPath":"${sourceFieldPath}","operator":"IN","rightValue":"${rightValue}"}', '[{"name":"sourceFieldPath","label":"条件源字段","type":"SOURCE_FIELD_PATH","required":true,"defaultStrategy":"CURRENT_SOURCE_FIELD"},{"name":"rightValue","label":"候选值集合","type":"TEXT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (20005, 'CONDITION_SOURCE_STARTS_WITH_VALUE', '条件-源字段以前缀开头', 'CONDITION', 20005, '{"leftPath":"${sourceFieldPath}","operator":"STARTS_WITH","rightValue":"${rightValue}"}', '[{"name":"sourceFieldPath","label":"条件源字段","type":"SOURCE_FIELD_PATH","required":true,"defaultStrategy":"CURRENT_SOURCE_FIELD"},{"name":"rightValue","label":"前缀值","type":"TEXT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (30001, 'COMPOSE_SEPARATOR_VALUE', '合成-分隔符拼接', 'COMPOSE', 30001, '{"type":"TEMPLATE","sourceFieldPaths":["${sourceFieldPaths}"],"separator":"${separator}"}', '[{"name":"sourceFieldPaths","label":"合成源字段","type":"SOURCE_FIELD_PATHS","required":true},{"name":"separator","label":"分隔符","type":"TEXT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (40001, 'TYPE_DATE_FORMAT_VALUE', '转换-日期格式', 'TYPE_CONVERSION', 40001, '{"type":"DATE_FORMAT","sourcePattern":"${sourcePattern}","targetPattern":"${targetPattern}"}', '[{"name":"sourcePattern","label":"源日期格式","type":"TEXT","required":true},{"name":"targetPattern","label":"目标日期格式","type":"TEXT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (40002, 'TYPE_DECIMAL_SCALE_VALUE', '转换-金额精度', 'TYPE_CONVERSION', 40002, '{"type":"DECIMAL_SCALE","scale":"${scale}","roundingMode":"${roundingMode}"}', '[{"name":"scale","label":"小数位数","type":"NUMBER","required":true},{"name":"roundingMode","label":"舍入模式","type":"SELECT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (40003, 'TYPE_BOOLEAN_NORMALIZE_VALUE', '转换-布尔值标准化', 'TYPE_CONVERSION', 40003, '{"type":"BOOLEAN_NORMALIZE","trueValues":["${trueValues}"],"falseValues":["${falseValues}"]}', '[{"name":"trueValues","label":"真值集合","type":"TEXT_ARRAY","required":true},{"name":"falseValues","label":"假值集合","type":"TEXT_ARRAY","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (40004, 'TYPE_NUMBER_NORMALIZE_VALUE', '转换-数字类型', 'TYPE_CONVERSION', 40004, '{"type":"NUMBER_NORMALIZE","numberType":"${numberType}"}', '[{"name":"numberType","label":"数字类型","type":"SELECT","required":true}]', 1, 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE
    rule_name = VALUES(rule_name),
    rule_type = VALUES(rule_type),
    source_template_id = VALUES(source_template_id),
    rule_config = VALUES(rule_config),
    template_params = VALUES(template_params),
    status = VALUES(status),
    updated_by = VALUES(updated_by),
    updated_at = NOW();


-- ============================================================
-- 来源：2026-06-12-mapping-rule-template.sql
-- ============================================================

-- 映射规则模板初始化
INSERT INTO sys_mapping_rule_template
(id, template_code, template_name, rule_type, rule_config, template_params, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES
    (10001, 'DEFAULT_STATIC_VALUE', '静态默认值', 'DEFAULT', '{"type":"STATIC","value":"${value}"}', '[{"name":"value","label":"默认值","type":"TEXT","required":true,"placeholder":"请输入默认值"}]', 20, 1, '默认值规则：固定值', 'system', NOW(), 'system', NOW()),
    (10002, 'DEFAULT_CONFIG_VALUE', '配置默认值', 'DEFAULT', '{"type":"CONFIG","key":"${key}"}', '[{"name":"key","label":"配置键","type":"TEXT","required":true,"placeholder":"请输入配置键"}]', 30, 1, '默认值规则：从受控配置读取默认值', 'system', NOW(), 'system', NOW()),
    (10003, 'DEFAULT_EXPRESSION_VALUE', '表达式默认值', 'DEFAULT', '{"type":"EXPRESSION","expression":"${expression}"}', '[{"name":"expression","label":"默认值表达式","type":"EXPRESSION","required":true,"placeholder":"请输入默认值表达式"}]', 40, 1, '默认值规则：通过白名单表达式计算默认值', 'system', NOW(), 'system', NOW()),
    (20001, 'CONDITION_SOURCE_EQ_VALUE', '源字段等于固定值', 'CONDITION', '{"leftPath":"${sourceFieldPath}","operator":"EQ","rightValue":"${rightValue}"}', '[{"name":"sourceFieldPath","label":"条件源字段","type":"SOURCE_FIELD_PATH","required":true,"defaultStrategy":"CURRENT_SOURCE_FIELD","placeholder":"请选择条件源字段"},{"name":"rightValue","label":"比较值","type":"TEXT","required":true,"placeholder":"请输入比较值"}]', 10, 1, '条件规则：源字段等于固定值', 'system', NOW(), 'system', NOW()),
    (20002, 'CONDITION_SOURCE_NOT_EMPTY', '源字段非空', 'CONDITION', '{"leftPath":"${sourceFieldPath}","operator":"NOT_EMPTY"}', '[{"name":"sourceFieldPath","label":"条件源字段","type":"SOURCE_FIELD_PATH","required":true,"defaultStrategy":"CURRENT_SOURCE_FIELD","placeholder":"请选择条件源字段"}]', 20, 1, '条件规则：源字段非空时生效', 'system', NOW(), 'system', NOW()),
    (20003, 'CONDITION_SOURCE_CONTAINS_VALUE', '源字段包含固定值', 'CONDITION', '{"leftPath":"${sourceFieldPath}","operator":"CONTAINS","rightValue":"${rightValue}"}', '[{"name":"sourceFieldPath","label":"条件源字段","type":"SOURCE_FIELD_PATH","required":true,"defaultStrategy":"CURRENT_SOURCE_FIELD","placeholder":"请选择条件源字段"},{"name":"rightValue","label":"包含值","type":"TEXT","required":true,"placeholder":"请输入包含值"}]', 30, 1, '条件规则：源字段包含固定值时生效', 'system', NOW(), 'system', NOW()),
    (20004, 'CONDITION_SOURCE_IN_VALUES', '源字段在候选集合中', 'CONDITION', '{"leftPath":"${sourceFieldPath}","operator":"IN","rightValue":"${rightValue}"}', '[{"name":"sourceFieldPath","label":"条件源字段","type":"SOURCE_FIELD_PATH","required":true,"defaultStrategy":"CURRENT_SOURCE_FIELD","placeholder":"请选择条件源字段"},{"name":"rightValue","label":"候选值集合","type":"TEXT","required":true,"placeholder":"多个值使用英文逗号分隔，例如 PAID,PENDING"}]', 40, 1, '条件规则：源字段在候选集合中时生效', 'system', NOW(), 'system', NOW()),
    (20005, 'CONDITION_SOURCE_STARTS_WITH_VALUE', '源字段以前缀开头', 'CONDITION', '{"leftPath":"${sourceFieldPath}","operator":"STARTS_WITH","rightValue":"${rightValue}"}', '[{"name":"sourceFieldPath","label":"条件源字段","type":"SOURCE_FIELD_PATH","required":true,"defaultStrategy":"CURRENT_SOURCE_FIELD","placeholder":"请选择条件源字段"},{"name":"rightValue","label":"前缀值","type":"TEXT","required":true,"placeholder":"请输入前缀值"}]', 50, 1, '条件规则：源字段以前缀开头时生效', 'system', NOW(), 'system', NOW()),
    (30001, 'COMPOSE_SEPARATOR_VALUE', '按分隔符合成字段', 'COMPOSE', '{"type":"TEMPLATE","sourceFieldPaths":["${sourceFieldPaths}"],"separator":"${separator}"}', '[{"name":"sourceFieldPaths","label":"合成源字段","type":"SOURCE_FIELD_PATHS","required":true,"placeholder":"请选择合成源字段"},{"name":"separator","label":"分隔符","type":"TEXT","required":true,"placeholder":"例如 .、-、/、空格"}]', 10, 1, '字段合成规则：多个源字段按分隔符拼接', 'system', NOW(), 'system', NOW()),
    (40001, 'TYPE_DATE_FORMAT_VALUE', '日期格式转换', 'TYPE_CONVERSION', '{"type":"DATE_FORMAT","sourcePattern":"${sourcePattern}","targetPattern":"${targetPattern}"}', '[{"name":"sourcePattern","label":"源日期格式","type":"TEXT","required":true,"placeholder":"例如 yyyyMMdd"},{"name":"targetPattern","label":"目标日期格式","type":"TEXT","required":true,"placeholder":"例如 yyyy-MM-dd"}]', 10, 1, '类型转换规则：日期格式转换', 'system', NOW(), 'system', NOW()),
    (40002, 'TYPE_DECIMAL_SCALE_VALUE', '小数精度转换', 'TYPE_CONVERSION', '{"type":"DECIMAL_SCALE","scale":"${scale}","roundingMode":"${roundingMode}"}', '[{"name":"scale","label":"小数位数","type":"NUMBER","required":true,"placeholder":"请输入小数位数"},{"name":"roundingMode","label":"舍入模式","type":"SELECT","required":true,"placeholder":"请选择舍入模式","options":[{"label":"四舍五入","value":"HALF_UP"},{"label":"直接截断","value":"DOWN"},{"label":"向上进位","value":"UP"}]}]', 20, 1, '类型转换规则：小数位数和舍入模式', 'system', NOW(), 'system', NOW()),
    (40003, 'TYPE_BOOLEAN_NORMALIZE_VALUE', '布尔值标准化', 'TYPE_CONVERSION', '{"type":"BOOLEAN_NORMALIZE","trueValues":["${trueValues}"],"falseValues":["${falseValues}"]}', '[{"name":"trueValues","label":"真值集合","type":"TEXT_ARRAY","required":true,"placeholder":"输入后回车添加，例如 true、Y、1"},{"name":"falseValues","label":"假值集合","type":"TEXT_ARRAY","required":true,"placeholder":"输入后回车添加，例如 false、N、0"}]', 30, 1, '类型转换规则：布尔值标准化', 'system', NOW(), 'system', NOW()),
    (40004, 'TYPE_NUMBER_NORMALIZE_VALUE', '数字类型转换', 'TYPE_CONVERSION', '{"type":"NUMBER_NORMALIZE","numberType":"${numberType}"}', '[{"name":"numberType","label":"数字类型","type":"SELECT","required":true,"placeholder":"请选择数字类型","options":[{"label":"整数","value":"INTEGER"},{"label":"长整数","value":"LONG"},{"label":"双精度小数","value":"DOUBLE"},{"label":"高精度小数","value":"BIG_DECIMAL"},{"label":"小数","value":"DECIMAL"}]}]', 40, 1, '类型转换规则：数字类型转换', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE
    template_name = VALUES(template_name),
    rule_type = VALUES(rule_type),
    rule_config = VALUES(rule_config),
    template_params = VALUES(template_params),
    sort = VALUES(sort),
    status = VALUES(status),
    remark = VALUES(remark),
    updated_by = VALUES(updated_by),
    updated_at = NOW();


-- ============================================================
-- 2. API 规则角色重构迁移前校验、历史数据回填与字典补齐
-- 来源：feature-api-rule-role-refactor-mysql-dml.sql（不包含迁移后校验）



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
set request_data_schema = request_data_definition
where request_data_schema is null;

update sys_api
set response_result_schema = response_structure_definition
where response_result_schema is null;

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

-- 角色归属字段归一化：SOURCE 不保留响应侧配置，TARGET 不保留请求加密与请求示例。
-- TARGET.request_data_schema 用于目标请求结构映射，不能清空。
update sys_api
set response_is_encrypted = 0,
    response_result_schema = null,
    response_data_schema = null,
    response_example = null
where api_role = 'SOURCE';

update sys_api
set request_is_encrypted = 0,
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

DELETE FROM sys_dict_group WHERE code IN ('requestDataSchema','responseResultSchema','targetParamRuleSchema','responseDataSchema','requestDataDefinition','responseStructureDefinition','requestStructureDefinition','requestDataSourceSchema','responseResultRuleSchema');
INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (202607010004, 'business', 'requestDataSchema', '请求结构解析', '源接口请求结构解析定义', 1, 0, '2026-07-03 08:43:41', '0', '2026-07-04 00:48:43', '0');
INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (202607010005, 'business', 'responseResultSchema', '响应模型解析', '目标接口响应模型解析定义', 1, 0, '2026-07-03 08:43:41', '0', '2026-07-04 00:48:43', '0');
INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (202607010006, 'business', 'targetParamRuleSchema', '目标入参规则', '任务调用目标接口时的入参组装规则', 1, 0, '2026-07-03 08:43:41', '0', '2026-07-04 00:48:43', '0');
INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (202607010007, 'business', 'responseDataSchema', '响应结构解析', '目标接口真实业务响应数据结构解析定义', 1, 0, '2026-07-03 14:40:45', '0', '2026-07-04 00:48:43', '0');
DELETE FROM sys_dict WHERE data_type IN ('requestDataSchema','responseResultSchema','targetParamRuleSchema','responseDataSchema','requestDataDefinition','responseStructureDefinition','requestStructureDefinition','requestDataSourceSchema','responseResultRuleSchema');
INSERT INTO sys_dict (id, parent_id, data_type, data_tags, data_code, data_name, data_value, universal_standard_code, remark, sort, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (2026070110011, '0', 'requestDataSchema', NULL, 'request_schema_dataInfo', '请求dataInfo结构', '{\"description\":\"请求dataInfo结构\",\"properties\":{\"dataInfo\":{\"type\":\"JSON\",\"description\":\"dataInfo\",\"required\":true,\"properties\":null,\"x-role\":\"request_data\"}},\"required\":false,\"type\":\"OBJECT\",\"x-role\":null}', NULL, NULL, 1, 1, 0, '2026-07-03 08:43:41', '0', '2026-07-03 14:40:45', '0');
INSERT INTO sys_dict (id, parent_id, data_type, data_tags, data_code, data_name, data_value, universal_standard_code, remark, sort, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (2026070110021, '0', 'requestDataSchema', NULL, 'request_schema_dataList', '请求dataList结构', '{\"description\":\"请求dataList结构\",\"properties\":{\"dataList\":{\"type\":\"JSON_ARRAY\",\"description\":\"dataList\",\"required\":true,\"properties\":null,\"x-role\":\"request_data\"}},\"required\":false,\"type\":\"OBJECT\",\"x-role\":null}', NULL, NULL, 1, 1, 0, '2026-07-03 08:43:41', '0', '2026-07-03 14:40:45', '0');
INSERT INTO sys_dict (id, parent_id, data_type, data_tags, data_code, data_name, data_value, universal_standard_code, remark, sort, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (2026070110311, '0', 'requestDataSchema', NULL, 'request_schema_json', '请求JSON结构', '{\"description\":\"JSON对象请求结构\",\"properties\":null,\"required\":false,\"type\":\"JSON\",\"x-role\":\"request_data\"}', NULL, NULL, 1, 1, 0, '2026-07-03 08:43:41', '0', '2026-07-03 14:40:45', '0');
INSERT INTO sys_dict (id, parent_id, data_type, data_tags, data_code, data_name, data_value, universal_standard_code, remark, sort, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (2026070110411, '0', 'requestDataSchema', NULL, 'request_schema_json_array', '请求JSON集合结构', '{\"description\":\"JSON对象集合结构\",\"properties\":null,\"required\":false,\"type\":\"JSON_ARRAY\",\"x-role\":\"request_data\"}', NULL, NULL, 1, 1, 0, '2026-07-03 08:43:41', '0', '2026-07-03 14:40:45', '0');
INSERT INTO sys_dict (id, parent_id, data_type, data_tags, data_code, data_name, data_value, universal_standard_code, remark, sort, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (2026070120011, '0', 'responseResultSchema', NULL, 'response_schema_quota', '限额响应信息模型', '{\"type\":\"OBJECT\",\"description\":\"响应信息模型\",\"required\":true,\"properties\":{\"code\":{\"type\":\"NUMBER\",\"description\":\"响应状态码\",\"required\":true,\"properties\":null,\"x-role\":\"status_code\"},\"message\":{\"type\":\"STRING\",\"description\":\"响应消息\",\"required\":true,\"properties\":null,\"x-role\":\"status_message\"},\"result\":{\"type\":\"OBJECT\",\"description\":\"返回值\",\"required\":false,\"properties\":null,\"x-role\":\"result_data\"},\"errorCode\":{\"type\":\"STRING\",\"description\":\"错误异常码\",\"required\":false,\"properties\":null,\"x-role\":\"error_code\"},\"errorMessage\":{\"type\":\"STRING\",\"description\":\"错误信息\",\"required\":false,\"properties\":null,\"x-role\":\"error_message\"}},\"x-role\":null}', NULL, NULL, 1, 1, 0, '2026-07-03 08:43:41', '0', '2026-07-03 14:40:45', '0');
INSERT INTO sys_dict (id, parent_id, data_type, data_tags, data_code, data_name, data_value, universal_standard_code, remark, sort, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (2026070120021, '0', 'responseResultSchema', NULL, 'response_schema_pinming', '品茗响应信息模型', '{\"type\":\"OBJECT\",\"description\":\"响应信息模型\",\"required\":true,\"properties\":{\"code\":{\"type\":\"NUMBER\",\"description\":\"响应状态码\",\"required\":true,\"properties\":null,\"x-role\":\"status_code\"},\"message\":{\"type\":\"STRING\",\"description\":\"响应消息\",\"required\":false,\"properties\":null,\"x-role\":\"status_message\"},\"data\":{\"type\":\"OBJECT\",\"description\":\"返回值\",\"required\":false,\"properties\":null,\"x-role\":\"result_data\"},\"errorCode\":{\"type\":\"STRING\",\"description\":\"错误异常码\",\"required\":false,\"properties\":null,\"x-role\":\"error_code\"},\"errorMsg\":{\"type\":\"STRING\",\"description\":\"响应消息\",\"required\":false,\"properties\":null,\"x-role\":\"error_message\"},\"msg\":{\"type\":\"STRING\",\"description\":\"响应消息\",\"required\":false,\"properties\":null,\"x-role\":\"error_message\"}},\"x-role\":null}', NULL, NULL, 2, 1, 0, '2026-07-03 08:43:41', '0', '2026-07-03 14:40:45', '0');
INSERT INTO sys_dict (id, parent_id, data_type, data_tags, data_code, data_name, data_value, universal_standard_code, remark, sort, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (2026070120031, '0', 'responseResultSchema', NULL, 'response_schema_financial', '金融服务平台响应信息模型', '{\"type\":\"OBJECT\",\"description\":\"响应信息模型\",\"required\":true,\"properties\":{\"body\":{\"type\":\"OBJECT\",\"description\":\"返回值\",\"required\":false,\"properties\":null,\"x-role\":\"result_data\"},\"respCode\":{\"type\":\"STRING\",\"description\":\"错误异常码\",\"required\":true,\"matchValue\":\"00000000\",\"properties\":null,\"x-role\":\"error_code\"},\"respMsg\":{\"type\":\"STRING\",\"description\":\"错误信息\",\"required\":false,\"properties\":null,\"x-role\":\"error_message\"}},\"x-role\":null}', NULL, NULL, 5, 1, 0, '2026-07-03 08:43:41', '0', '2026-07-03 14:40:45', '0');
INSERT INTO sys_dict (id, parent_id, data_type, data_tags, data_code, data_name, data_value, universal_standard_code, remark, sort, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (2026070120041, '0', 'responseResultSchema', NULL, 'response_schema_ zhengcaiyun', '政采云响应信息模型', '{\"type\":\"OBJECT\",\"description\":\"响应信息模型\",\"required\":true,\"properties\":{\"code\":{\"type\":\"NUMBER\",\"description\":\"响应状态码\",\"required\":true,\"properties\":null,\"x-role\":\"status_code\"},\"msg\":{\"type\":\"STRING\",\"description\":\"响应消息\",\"required\":false,\"properties\":null,\"x-role\":\"error_message\"},\"data\":{\"type\":\"OBJECT\",\"description\":\"返回值\",\"required\":false,\"properties\":null,\"x-role\":\"result_data\"},\"result\":{\"type\":\"OBJECT\",\"description\":\"返回值\",\"required\":false,\"properties\":null,\"x-role\":\"result_data\"},\"errorCode\":{\"type\":\"STRING\",\"description\":\"错误异常码\",\"required\":false,\"properties\":null,\"x-role\":\"error_code\"},\"errorMessage\":{\"type\":\"STRING\",\"description\":\"错误信息\",\"required\":false,\"properties\":null,\"x-role\":\"error_message\"}},\"x-role\":null}', NULL, NULL, 4, 1, 0, '2026-07-03 08:43:41', '0', '2026-07-03 14:40:45', '0');
INSERT INTO sys_dict (id, parent_id, data_type, data_tags, data_code, data_name, data_value, universal_standard_code, remark, sort, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (2026070120051, '0', 'responseResultSchema', NULL, 'response_schema_gtxd', '国泰新点响应信息模型', '{\"type\":\"OBJECT\",\"description\":\"响应信息模型\",\"required\":false,\"properties\":{\"code\":{\"type\":\"NUMBER\",\"description\":\"响应状态码\",\"required\":true,\"properties\":null,\"x-role\":\"status_code\"},\"message\":{\"type\":\"STRING\",\"description\":\"响应消息\",\"required\":false,\"properties\":null,\"x-role\":\"status_message\"},\"data\":{\"type\":\"OBJECT\",\"description\":\"返回值\",\"required\":false,\"properties\":null,\"x-role\":\"result_data\"},\"errorCode\":{\"type\":\"STRING\",\"description\":\"错误异常码\",\"required\":false,\"properties\":null,\"x-role\":\"error_code\"},\"errorMessage\":{\"type\":\"STRING\",\"description\":\"错误信息\",\"required\":false,\"properties\":null,\"x-role\":\"error_message\"}},\"x-role\":null}', NULL, NULL, 3, 1, 0, '2026-07-03 08:43:41', '0', '2026-07-03 14:40:45', '0');
INSERT INTO sys_dict (id, parent_id, data_type, data_tags, data_code, data_name, data_value, universal_standard_code, remark, sort, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (2026070121011, '0', 'responseDataSchema', NULL, 'response_data_schema_json', '响应JSON结构', '{\"description\":\"JSON对象响应结构\",\"properties\":null,\"required\":false,\"type\":\"JSON\",\"x-role\":\"response_data\"}', NULL, NULL, 1, 1, 0, '2026-07-04 11:38:30', '0', '2026-07-04 11:38:30', '0');
INSERT INTO sys_dict (id, parent_id, data_type, data_tags, data_code, data_name, data_value, universal_standard_code, remark, sort, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (2026070121021, '0', 'responseDataSchema', NULL, 'response_data_schema_json_array', '响应JSON集合结构', '{\"description\":\"JSON对象集合响应结构\",\"properties\":null,\"required\":false,\"type\":\"JSON_ARRAY\",\"x-role\":\"response_data\"}', NULL, NULL, 2, 1, 0, '2026-07-04 11:38:30', '0', '2026-07-04 11:38:30', '0');
INSERT INTO sys_dict (id, parent_id, data_type, data_tags, data_code, data_name, data_value, universal_standard_code, remark, sort, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (2026070130011, '0', 'targetParamRuleSchema', NULL, 'target_request_schema_financial', '目标入参请求结构-一体化', '{\"description\":\"目标入参请求结构-一体化\",\"properties\":{\"sign\":{\"type\":\"STRING\",\"description\":\"签名\",\"required\":false,\"properties\":null,\"datasource\":\"\"},\"cstNo\":{\"type\":\"STRING\",\"description\":\"客户编号\",\"required\":true,\"properties\":null,\"datasource\":\"environment_variable\"},\"version\":{\"type\":\"STRING\",\"description\":\"版本号\",\"required\":true,\"properties\":null,\"datasource\":\"environment_variable\"},\"platNo\":{\"type\":\"STRING\",\"description\":\"平台编号\",\"required\":false,\"properties\":null,\"datasource\":\"environment_variable\"},\"body\":{\"type\":\"OBJECT\",\"description\":\"请求数据\",\"required\":false,\"properties\":{\"param\":{\"type\":\"STRING\",\"description\":\"请求数据\",\"required\":true,\"properties\":null,\"datasource\":\"transform_task\"}}},\"signType\":{\"type\":\"STRING\",\"description\":\"签名类型\",\"required\":false,\"properties\":null,\"datasource\":\"environment_variable\"}},\"required\":true,\"type\":\"OBJECT\"}', NULL, NULL, 1, 1, 0, '2026-07-03 08:43:41', '0', '2026-07-03 14:40:45', '0');
INSERT INTO sys_dict (id, parent_id, data_type, data_tags, data_code, data_name, data_value, universal_standard_code, remark, sort, status, is_delete, created_at, created_by, updated_at, updated_by) VALUES (2026070130021, '0', 'targetParamRuleSchema', NULL, 'target_request_schema_normal', '目标入参请求结构-标准', '{\"description\":\"目标入参请求结构-标准\",\"properties\":{\"sign\":{\"type\":\"STRING\",\"description\":\"签名\",\"required\":false,\"properties\":null,\"datasource\":\"request_param\"},\"code\":{\"type\":\"STRING\",\"description\":\"接口编码\",\"required\":true,\"properties\":null,\"datasource\":\"request_param\"},\"param\":{\"type\":\"STRING\",\"description\":\"请求数据\",\"required\":false,\"properties\":null,\"datasource\":\"transform_task\"},\"timestamp\":{\"type\":\"STRING\",\"description\":\"时间戳\",\"required\":false,\"properties\":null,\"datasource\":\"request_param\"},\"nonce\":{\"type\":\"STRING\",\"description\":\"随机值\",\"required\":false,\"properties\":null,\"datasource\":\"request_param\"}},\"required\":true,\"type\":\"OBJECT\"}', NULL, NULL, 1, 1, 0, '2026-07-03 08:43:41', '0', '2026-07-03 14:40:45', '0');

-- ============================================================
-- 3. 工作流字典与示例流程数据初始化
-- 来源：feat-basic-workflow-mysql-dml.sql


BEGIN;
INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190001, 'business', 'workflowBizType', '工作流业务类型', '工作流定义可选择的业务类型', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_group WHERE code = 'workflowBizType' AND is_delete = 0
);

INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190002, '0', 'workflowBizType', 'PROJECT', '项目', 'PROJECT', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict WHERE data_type = 'workflowBizType' AND data_value = 'PROJECT' AND is_delete = 0
);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190003, 'business', 'workflowTriggerType', '工作流触发类型', '工作流触发规则支持的触发类型', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict_group WHERE code = 'workflowTriggerType' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190004, '0', 'workflowTriggerType', 'MODEL', '模型', 'MODEL', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowTriggerType' AND data_value = 'MODEL' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190005, '0', 'workflowTriggerType', 'EVENT', '事件', 'EVENT', 2, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowTriggerType' AND data_value = 'EVENT' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190006, '0', 'workflowTriggerType', 'MANUAL', '手动', 'MANUAL', 3, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowTriggerType' AND data_value = 'MANUAL' AND is_delete = 0);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190007, 'business', 'workflowNodeType', '工作流任务节点类型', '工作流任务节点定义支持的节点类型', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict_group WHERE code = 'workflowNodeType' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190008, '0', 'workflowNodeType', 'START', '开始', 'START', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeType' AND data_value = 'START' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190009, '0', 'workflowNodeType', 'TASK', '任务', 'TASK', 2, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeType' AND data_value = 'TASK' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190010, '0', 'workflowNodeType', 'GATEWAY', '网关', 'GATEWAY', 3, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeType' AND data_value = 'GATEWAY' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190011, '0', 'workflowNodeType', 'END', '结束', 'END', 4, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeType' AND data_value = 'END' AND is_delete = 0);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190012, 'business', 'workflowRunMode', '工作流运行模式', '工作流任务节点运行模式', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict_group WHERE code = 'workflowRunMode' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190013, '0', 'workflowRunMode', 'SYNC', '同步', 'SYNC', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowRunMode' AND data_value = 'SYNC' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190014, '0', 'workflowRunMode', 'ASYNC', '异步', 'ASYNC', 2, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowRunMode' AND data_value = 'ASYNC' AND is_delete = 0);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190015, 'business', 'workflowFailStrategy', '工作流失败策略', '工作流任务节点失败后的推进策略', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict_group WHERE code = 'workflowFailStrategy' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190016, '0', 'workflowFailStrategy', 'STOP', '停止', 'STOP', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowFailStrategy' AND data_value = 'STOP' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190017, '0', 'workflowFailStrategy', 'CONTINUE', '继续', 'CONTINUE', 2, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowFailStrategy' AND data_value = 'CONTINUE' AND is_delete = 0);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190026, 'business', 'workflowInstanceStatus', '工作流实例状态', '工作流实例运行状态', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict_group WHERE code = 'workflowInstanceStatus' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190027, '0', 'workflowInstanceStatus', 'RUNNING', '运行中', 'RUNNING', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowInstanceStatus' AND data_value = 'RUNNING' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190028, '0', 'workflowInstanceStatus', 'SUCCESS', '成功', 'SUCCESS', 2, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowInstanceStatus' AND data_value = 'SUCCESS' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190029, '0', 'workflowInstanceStatus', 'FAILED', '失败', 'FAILED', 3, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowInstanceStatus' AND data_value = 'FAILED' AND is_delete = 0);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190030, 'business', 'workflowNodeInstanceStatus', '工作流任务节点实例状态', '工作流任务节点实例运行状态', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict_group WHERE code = 'workflowNodeInstanceStatus' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190031, '0', 'workflowNodeInstanceStatus', 'WAITING', '等待依赖', 'WAITING', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeInstanceStatus' AND data_value = 'WAITING' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190032, '0', 'workflowNodeInstanceStatus', 'READY', '待执行', 'READY', 2, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeInstanceStatus' AND data_value = 'READY' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190033, '0', 'workflowNodeInstanceStatus', 'RUNNING', '运行中', 'RUNNING', 3, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeInstanceStatus' AND data_value = 'RUNNING' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190034, '0', 'workflowNodeInstanceStatus', 'SUCCESS', '成功', 'SUCCESS', 4, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeInstanceStatus' AND data_value = 'SUCCESS' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190035, '0', 'workflowNodeInstanceStatus', 'FAILED', '失败', 'FAILED', 5, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeInstanceStatus' AND data_value = 'FAILED' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190036, '0', 'workflowNodeInstanceStatus', 'SKIPPED', '已跳过', 'SKIPPED', 6, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeInstanceStatus' AND data_value = 'SKIPPED' AND is_delete = 0);

INSERT INTO sys_workflow_definition (id, workflow_key, workflow_name, biz_type, version, orchestration_enabled, status, created_at, updated_at) VALUES (2068869436156674050, 'project_workflow', '工程项目工作流', 'PROJECT', 1, 0, 1, '2026-06-22 09:31:26', '2026-06-22 09:31:26');
INSERT INTO sys_workflow_definition (id, workflow_key, workflow_name, biz_type, version, orchestration_enabled, status, created_at, updated_at) VALUES (2068883782001864706, 'purchase_project_workflow', '采购项目工作流', 'PROJECT', 1, 0, 1, '2026-06-22 10:28:26', '2026-06-22 10:28:26');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966772999798784, 2068869436156674050, 'xe_push_project_section', '项目标段信息推送（工程）', 'START', 'xe_push_project_section', '项目标段信息推送（工程）', 'SYNC', NULL, 1, 'CONTINUE', 1, 1, '2026-06-24 19:48:00', '2026-06-24 19:48:00');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966772999798789, 2068869436156674050, 'jy_push_trading_node', '交易节点新增/变更', 'TASK', 'jy_push_trading_node', '交易节点新增/变更', 'SYNC', NULL, 1, 'CONTINUE', 2, 1, '2026-06-22 09:32:46', '2026-06-22 09:32:46');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966772999798791, 2068869436156674050, 'jy_push_trading_notice', '交易公告新增（待审批推送）', 'TASK', 'jy_push_trading_notice', '交易公告新增（待审批推送）', 'SYNC', NULL, 1, 'CONTINUE', 3, 1, '2026-06-22 09:35:12', '2026-06-22 09:35:12');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966772999798793, 2068869436156674050, 'xe_push_trading_notice_approval', '交易公告审批完成通知', 'TASK', 'xe_push_trading_notice_approval', '交易公告审批完成通知', 'SYNC', NULL, 1, 'CONTINUE', 4, 1, '2026-06-22 09:36:11', '2026-06-22 09:36:11');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966772999798795, 2068869436156674050, 'jy_push_bid_opening', '开标信息推送', 'TASK', 'jy_push_bid_opening', '开标信息推送', 'SYNC', NULL, 1, 'CONTINUE', 5, 1, '2026-06-22 09:36:39', '2026-06-22 09:36:39');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966876087287808, 2068869436156674050, 'jy_push_expert_consultation', '评审咨询会信息推送', 'TASK', 'jy_push_expert_consultation', '评审咨询会信息推送', 'SYNC', NULL, 1, 'CONTINUE', 6, 1, '2026-06-22 09:36:55', '2026-06-22 09:36:55');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966876087287812, 2068869436156674050, 'jy_push_expert', '评审人员信息推送', 'TASK', 'jy_push_expert', '评审人员信息推送', 'SYNC', NULL, 1, 'CONTINUE', 7, 1, '2026-06-22 09:37:48', '2026-06-22 09:37:48');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966876087287833, 2068869436156674050, 'jy_push_expert_result', '评审结果信息推送', 'TASK', 'jy_push_expert_result', '评审结果信息推送', 'SYNC', NULL, 1, 'CONTINUE', 8, 1, '2026-06-22 09:38:04', '2026-06-22 09:38:04');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966935868702720, 2068869436156674050, 'jy_push_expert_result_details', '评审结果明细信息推送', 'TASK', 'jy_push_expert_result_details', '评审结果明细信息推送', 'SYNC', NULL, 1, 'CONTINUE', 9, 1, '2026-06-22 09:38:22', '2026-06-22 09:38:22');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966935868702733, 2068869436156674050, 'jy_push_project_abnormal', '交易异常信息推送', 'TASK', 'jy_push_project_abnormal', '交易异常信息推送', 'SYNC', NULL, 1, 'CONTINUE', 10, 1, '2026-06-22 09:39:49', '2026-06-22 09:39:49');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966935868702743, 2068869436156674050, 'xe_push_project_contract', '合同备案信息推送', 'END', 'xe_push_project_contract', '合同备案信息推送', 'SYNC', NULL, 1, 'CONTINUE', 12, 1, '2026-06-22 09:57:37', '2026-06-22 09:57:37');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967177951473664, 2068883782001864706, 'xe_push_project_section_procurement', '项目标段信息推送（采购）', 'START', 'xe_push_project_section_procurement', '项目标段信息推送（采购）', 'SYNC', NULL, 0, 'CONTINUE', 1, 1, '2026-06-24 19:47:38', '2026-06-24 19:47:38');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967177951473665, 2068883782001864706, 'jy_push_trading_node', '交易节点新增/变更', 'TASK', 'jy_push_trading_node', '交易节点新增/变更', 'SYNC', NULL, 1, 'CONTINUE', 2, 1, '2026-06-22 09:32:46', '2026-06-22 09:32:46');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967177951473666, 2068883782001864706, 'jy_push_trading_notice', '交易公告新增（待审批推送）', 'TASK', 'jy_push_trading_notice', '交易公告新增（待审批推送）', 'SYNC', NULL, 1, 'CONTINUE', 3, 1, '2026-06-22 09:35:12', '2026-06-22 09:35:12');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967177951473667, 2068883782001864706, 'xe_push_trading_notice_approval', '交易公告审批完成通知', 'TASK', 'xe_push_trading_notice_approval', '交易公告审批完成通知', 'SYNC', NULL, 1, 'CONTINUE', 4, 1, '2026-06-22 09:36:11', '2026-06-22 09:36:11');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967177951473668, 2068883782001864706, 'jy_push_bid_opening', '开标信息推送', 'TASK', 'jy_push_bid_opening', '开标信息推送', 'SYNC', NULL, 1, 'CONTINUE', 5, 1, '2026-06-22 09:36:39', '2026-06-22 09:36:39');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967177951473669, 2068883782001864706, 'jy_push_expert_consultation', '评审咨询会信息推送', 'TASK', 'jy_push_expert_consultation', '评审咨询会信息推送', 'SYNC', NULL, 1, 'CONTINUE', 6, 1, '2026-06-22 09:36:55', '2026-06-22 09:36:55');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967256066138112, 2068883782001864706, 'jy_push_expert', '评审人员信息推送', 'TASK', 'jy_push_expert', '评审人员信息推送', 'SYNC', NULL, 1, 'CONTINUE', 7, 1, '2026-06-22 09:37:48', '2026-06-22 09:37:48');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967256066138113, 2068883782001864706, 'jy_push_expert_result', '评审结果信息推送', 'TASK', 'jy_push_expert_result', '评审结果信息推送', 'SYNC', NULL, 1, 'CONTINUE', 8, 1, '2026-06-22 09:38:04', '2026-06-22 09:38:04');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967256066138114, 2068883782001864706, 'jy_push_expert_result_details', '评审结果明细信息推送', 'TASK', 'jy_push_expert_result_details', '评审结果明细信息推送', 'SYNC', NULL, 1, 'CONTINUE', 9, 1, '2026-06-22 09:38:22', '2026-06-22 09:38:22');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967256066138115, 2068883782001864706, 'jy_push_project_abnormal', '交易异常信息推送', 'TASK', 'jy_push_project_abnormal', '交易异常信息推送', 'SYNC', NULL, 1, 'CONTINUE', 10, 1, '2026-06-22 09:39:49', '2026-06-22 09:39:49');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967256066138116, 2068883782001864706, 'xe_push_project_contract', '合同备案信息推送', 'END', 'xe_push_project_contract', '合同备案信息推送', 'SYNC', NULL, 1, 'CONTINUE', 12, 1, '2026-06-22 09:57:37', '2026-06-22 09:57:37');
INSERT INTO sys_workflow_trigger (id, workflow_id, trigger_type, start_model_code, trigger_node_key, business_key_code, business_key_name, business_key_expr, business_object_name_code, business_object_name, business_object_name_expr, match_condition, priority, status, created_at, updated_at) VALUES (2068883171936153602, 2068869436156674050, 'MODEL', 'xe_push_project_section', 'xe_push_project_section', 'projectCode', '项目编码', '$.projectCode', 'projectName', '项目名称', '$.projectName', NULL, 0, 1, '2026-06-22 10:26:01', '2026-06-24 19:48:00');
INSERT INTO sys_workflow_trigger (id, workflow_id, trigger_type, start_model_code, trigger_node_key, business_key_code, business_key_name, business_key_expr, business_object_name_code, business_object_name, business_object_name_expr, match_condition, priority, status, created_at, updated_at) VALUES (2069745522616852482, 2068883782001864706, 'MODEL', 'xe_push_project_section_procurement', 'xe_push_project_section_procurement', 'projectCode', '项目编码', '$.projectCode', 'projectName', '项目名称', '$.projectName', NULL, 0, 1, '2026-06-24 19:32:41', '2026-06-24 19:47:38');
COMMIT;


-- ============================================================
-- 4. 字段类型归一化
-- 来源：feat-field-type-normalize-mysql-dml.sql

-- 字段类型规范化：移除 ARRAY_* 派生类型，集合由父字段 ARRAY + 子字段标量类型表达。
-- 执行目的：
--   1. 将历史 ARRAY_* 字段类型刷新为对应的真实标量类型；
--   2. 清理 fieldType 字典中的 ARRAY_* 选项。
-- 缓存清理标识：
--   1. 字段表直接更新绕过 ApiRepository.clearApiDataCache，需要清理 API 定义缓存：
--      data-gateway:api_data:*、data-gateway:api:*
--   2. 字典表直接更新绕过 DictRepository.delCache，需要清理字段类型字典缓存：
--      data-gateway:dict_data_type:fieldType、data-gateway:dict:*

BEGIN;

UPDATE sys_api_request_field
SET field_type = CASE field_type
                     WHEN 'ARRAY_STRING' THEN 'STRING'
                     WHEN 'ARRAY_NUMBER' THEN 'NUMBER'
                     WHEN 'ARRAY_BOOLEAN' THEN 'BOOLEAN'
                     WHEN 'ARRAY_BIG_DECIMAL' THEN 'BIG_DECIMAL'
                     WHEN 'ARRAY_LOCAL_DATE' THEN 'LOCAL_DATE'
                     WHEN 'ARRAY_LOCAL_DATE_TIME' THEN 'LOCAL_DATE_TIME'
                     ELSE field_type
    END
WHERE field_type IN ('ARRAY_STRING', 'ARRAY_NUMBER', 'ARRAY_BOOLEAN', 'ARRAY_BIG_DECIMAL', 'ARRAY_LOCAL_DATE', 'ARRAY_LOCAL_DATE_TIME');

UPDATE sys_api_response_field
SET field_type = CASE field_type
                     WHEN 'ARRAY_STRING' THEN 'STRING'
                     WHEN 'ARRAY_NUMBER' THEN 'NUMBER'
                     WHEN 'ARRAY_BOOLEAN' THEN 'BOOLEAN'
                     WHEN 'ARRAY_BIG_DECIMAL' THEN 'BIG_DECIMAL'
                     WHEN 'ARRAY_LOCAL_DATE' THEN 'LOCAL_DATE'
                     WHEN 'ARRAY_LOCAL_DATE_TIME' THEN 'LOCAL_DATE_TIME'
                     ELSE field_type
    END
WHERE field_type IN ('ARRAY_STRING', 'ARRAY_NUMBER', 'ARRAY_BOOLEAN', 'ARRAY_BIG_DECIMAL', 'ARRAY_LOCAL_DATE', 'ARRAY_LOCAL_DATE_TIME');

UPDATE sys_model_data
SET field_type = CASE field_type
                     WHEN 'ARRAY_STRING' THEN 'STRING'
                     WHEN 'ARRAY_NUMBER' THEN 'NUMBER'
                     WHEN 'ARRAY_BOOLEAN' THEN 'BOOLEAN'
                     WHEN 'ARRAY_BIG_DECIMAL' THEN 'BIG_DECIMAL'
                     WHEN 'ARRAY_LOCAL_DATE' THEN 'LOCAL_DATE'
                     WHEN 'ARRAY_LOCAL_DATE_TIME' THEN 'LOCAL_DATE_TIME'
                     ELSE field_type
    END
WHERE field_type IN ('ARRAY_STRING', 'ARRAY_NUMBER', 'ARRAY_BOOLEAN', 'ARRAY_BIG_DECIMAL', 'ARRAY_LOCAL_DATE', 'ARRAY_LOCAL_DATE_TIME');

COMMIT;


-- ============================================================
-- 5. 模型/模型数据租户范围回填
-- 来源：feat-model-scope-mysql-dml.sql

-- ============================================================
-- 文件：feat-model-scope-mysql-dml.sql
-- 数据库：MySQL  |  类型：DML
-- 说明：从 sys_api、sys_api_request_field、sys_api_response_field 回填模型/模型字段租户范围
-- 执行前提：已完成 feat-model-scope-mysql-ddl.sql
-- ============================================================

-- 1. 回填模型租户范围：租户只要配置过某 model_code 的 API，即认为使用该模型。
INSERT INTO sys_model_scope (
    id, model_id, tenant_id, tenant_name, created_by, created_at, updated_by, updated_at
)
SELECT
    UUID_SHORT(),
    src.model_id,
    src.tenant_id,
    src.tenant_name,
    'migration',
    NOW(),
    'migration',
    NOW()
FROM (
    SELECT DISTINCT
        m.id AS model_id,
        a.tenant_id,
        COALESCE(t.name, a.tenant_id) AS tenant_name
    FROM sys_api a
    JOIN sys_model m
      ON m.code = a.model_code
     AND (m.type = a.app_type OR a.app_type IS NULL OR a.app_type = '')
    LEFT JOIN tenant_info t ON t.tenant_id = a.tenant_id
    WHERE a.tenant_id IS NOT NULL
      AND a.tenant_id <> ''
      AND a.model_code IS NOT NULL
      AND a.model_code <> ''
) src
ON DUPLICATE KEY UPDATE
    tenant_name = VALUES(tenant_name),
    updated_by = VALUES(updated_by),
    updated_at = VALUES(updated_at);


-- 2. 回填模型字段租户范围：请求字段与响应字段都纳入统计。
INSERT INTO sys_model_data_scope (
    id, model_data_id, model_id, tenant_id, tenant_name, created_by, created_at, updated_by, updated_at
)
SELECT
    UUID_SHORT(),
    src.model_data_id,
    src.model_id,
    src.tenant_id,
    src.tenant_name,
    'migration',
    NOW(),
    'migration',
    NOW()
FROM (
    SELECT DISTINCT
        md.id AS model_data_id,
        md.model_id,
        a.tenant_id,
        COALESCE(t.name, a.tenant_id) AS tenant_name
    FROM sys_api_request_field rf
    JOIN sys_api a ON a.id = rf.api_id
    JOIN sys_model_data md ON md.id = rf.model_data_id
    JOIN sys_model m
      ON m.id = md.model_id
     AND m.code = a.model_code
     AND (m.type = a.app_type OR a.app_type IS NULL OR a.app_type = '')
    LEFT JOIN tenant_info t ON t.tenant_id = a.tenant_id
    WHERE rf.model_data_id IS NOT NULL
      AND a.tenant_id IS NOT NULL
      AND a.tenant_id <> ''

    UNION

    SELECT DISTINCT
        md.id AS model_data_id,
        md.model_id,
        a.tenant_id,
        COALESCE(t.name, a.tenant_id) AS tenant_name
    FROM sys_api_response_field rf
    JOIN sys_api a ON a.id = rf.api_id
    JOIN sys_model_data md ON md.id = rf.model_data_id
    JOIN sys_model m
      ON m.id = md.model_id
     AND m.code = a.model_code
     AND (m.type = a.app_type OR a.app_type IS NULL OR a.app_type = '')
    LEFT JOIN tenant_info t ON t.tenant_id = a.tenant_id
    WHERE rf.model_data_id IS NOT NULL
      AND a.tenant_id IS NOT NULL
      AND a.tenant_id <> ''
) src
ON DUPLICATE KEY UPDATE
    model_id = VALUES(model_id),
    tenant_name = VALUES(tenant_name),
    updated_by = VALUES(updated_by),
    updated_at = VALUES(updated_at);
