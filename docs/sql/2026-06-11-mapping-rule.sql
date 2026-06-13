CREATE TABLE sys_mapping_rule (
    id bigint NOT NULL COMMENT '主键ID',
    rule_code varchar(64) NOT NULL COMMENT '规则编码',
    rule_name varchar(128) NOT NULL COMMENT '规则名称',
    rule_type varchar(32) NOT NULL COMMENT '规则类型：DEFAULT、CONDITION、COMPOSE、TYPE_CONVERSION',
    source_template_id bigint NULL COMMENT '来源模板ID',
    rule_config text NOT NULL COMMENT '规则配置JSON',
    template_params text NULL COMMENT '规则模板参数JSON',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    created_by varchar(64) NULL COMMENT '创建人',
    created_at datetime NULL COMMENT '创建时间',
    updated_by varchar(64) NULL COMMENT '更新人',
    updated_at datetime NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_rule_code (rule_code)
) COMMENT='映射通用规则表';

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

ALTER TABLE sys_field_mapping
    ADD COLUMN default_rule_id bigint NULL COMMENT '默认值规则ID' AFTER value_mapping_id,
    ADD COLUMN condition_rule_id bigint NULL COMMENT '条件映射规则ID' AFTER default_rule_id,
    ADD COLUMN compose_rule_id bigint NULL COMMENT '字段合成规则ID' AFTER condition_rule_id,
    ADD COLUMN type_conversion_rule_id bigint NULL COMMENT '类型转换规则ID' AFTER compose_rule_id;
