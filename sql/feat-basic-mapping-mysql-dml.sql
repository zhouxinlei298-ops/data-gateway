-- ============================================================
-- 文件：feat-basic-mapping-mysql-dml.sql
-- 分支：feat-basic-mapping  |  数据库：MySQL  |  类型：DML
-- 说明：字段映射取值模式初始化、value_mapping 兼容迁移、映射规则与模板初始化数据
-- 来源：合并自 2026-06-10-field-mapping-mode.sql、2026-06-11-mapping-rule.sql、2026-06-12-mapping-rule-template.sql
-- 命名规则：{分支名}-{数据库类型}-{ddl|dml}.sql
-- ============================================================
--
-- ⚠️ 执行顺序（与 ddl 文件配合，务必遵守）：
--   1. 先执行 feat-basic-mapping-mysql-ddl.sql「Part 1」
--   2. 执行本文件（全部 DML）
--   3. 再回到 ddl 文件执行「Part 2」
--      —— 下文「兼容迁移」段依赖 sys_api_request_field.value_mapping_id 仍存在，
--         故本文件必须在 ddl Part 2（DROP 该列）之前完成。
-- ============================================================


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

-- 故在数据迁移完成后，从 API 字段定义表移除该列。
ALTER TABLE sys_api_request_field
DROP COLUMN value_mapping_id;