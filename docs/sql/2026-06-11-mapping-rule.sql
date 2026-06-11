CREATE TABLE sys_mapping_rule (
    id bigint NOT NULL COMMENT '主键ID',
    rule_code varchar(64) NOT NULL COMMENT '规则编码',
    rule_name varchar(128) NOT NULL COMMENT '规则名称',
    rule_type varchar(32) NOT NULL COMMENT '规则类型：DEFAULT、CONDITION、COMPOSE、TYPE_CONVERSION',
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

INSERT INTO sys_mapping_rule (id, rule_code, rule_name, rule_type, rule_config, template_params, status, created_by, created_at, updated_by, updated_at)
VALUES
    (10001, 'DEFAULT_STATIC_EMPTY', '默认值-空字符串', 'DEFAULT', '{"type":"STATIC","value":""}', '[{"name":"value","label":"默认值","type":"TEXT","required":false}]', 1, 'system', NOW(), 'system', NOW()),
    (10002, 'DEFAULT_STATIC_UNKNOWN', '默认值-UNKNOWN', 'DEFAULT', '{"type":"STATIC","value":"UNKNOWN"}', '[{"name":"value","label":"默认值","type":"TEXT","required":false}]', 1, 'system', NOW(), 'system', NOW()),
    (10003, 'DEFAULT_CURRENT_DATETIME', '默认值-当前时间', 'DEFAULT', '{"type":"EXPRESSION","expression":"now(''yyyy-MM-dd HH:mm:ss'')"}', '[{"name":"expression","label":"默认值表达式","type":"EXPRESSION","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (10004, 'DEFAULT_UUID', '默认值-UUID', 'DEFAULT', '{"type":"EXPRESSION","expression":"uuid()"}', '[{"name":"expression","label":"默认值表达式","type":"EXPRESSION","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (20001, 'CONDITION_SOURCE_EQ_PAID', '条件-源字段等于PAID', 'CONDITION', '{"leftPath":"${sourceFieldPath}","operator":"EQ","rightValue":"PAID"}', '[{"name":"sourceFieldPath","label":"条件源字段","type":"SOURCE_FIELD_PATH","required":true,"defaultStrategy":"CURRENT_SOURCE_FIELD"},{"name":"rightValue","label":"比较值","type":"TEXT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (20002, 'CONDITION_SOURCE_NOT_EMPTY', '条件-源字段非空', 'CONDITION', '{"leftPath":"${sourceFieldPath}","operator":"NOT_EMPTY"}', '[{"name":"sourceFieldPath","label":"条件源字段","type":"SOURCE_FIELD_PATH","required":true,"defaultStrategy":"CURRENT_SOURCE_FIELD"}]', 1, 'system', NOW(), 'system', NOW()),
    (30001, 'COMPOSE_FULL_NAME', '合成-姓名拼接', 'COMPOSE', '{"type":"TEMPLATE","sourceFieldPaths":["${sourceFieldPaths}"],"template":"${firstName} ${lastName}"}', '[{"name":"sourceFieldPaths","label":"合成源字段","type":"SOURCE_FIELD_PATHS","required":true},{"name":"template","label":"合成模板","type":"TEXT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (40001, 'TYPE_DATE_YYYYMMDD_TO_DATE', '转换-日期yyyyMMdd转yyyy-MM-dd', 'TYPE_CONVERSION', '{"type":"DATE_FORMAT","sourcePattern":"yyyyMMdd","targetPattern":"yyyy-MM-dd"}', '[{"name":"sourcePattern","label":"源日期格式","type":"TEXT","required":true},{"name":"targetPattern","label":"目标日期格式","type":"TEXT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (40002, 'TYPE_DATETIME_COMPACT_TO_STANDARD', '转换-时间yyyyMMddHHmmss转标准时间', 'TYPE_CONVERSION', '{"type":"DATE_FORMAT","sourcePattern":"yyyyMMddHHmmss","targetPattern":"yyyy-MM-dd HH:mm:ss"}', '[{"name":"sourcePattern","label":"源时间格式","type":"TEXT","required":true},{"name":"targetPattern","label":"目标时间格式","type":"TEXT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (40003, 'TYPE_DECIMAL_SCALE_2', '转换-金额保留2位', 'TYPE_CONVERSION', '{"type":"DECIMAL_SCALE","scale":2,"roundingMode":"HALF_UP"}', '[{"name":"scale","label":"小数位数","type":"NUMBER","required":true},{"name":"roundingMode","label":"舍入模式","type":"SELECT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (40004, 'TYPE_BOOLEAN_NORMALIZE', '转换-布尔值标准化', 'TYPE_CONVERSION', '{"type":"BOOLEAN_NORMALIZE","trueValues":["true","1","y","yes","是"],"falseValues":["false","0","n","no","否"]}', '[{"name":"trueValues","label":"真值集合","type":"TEXT_ARRAY","required":true},{"name":"falseValues","label":"假值集合","type":"TEXT_ARRAY","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (40005, 'TYPE_NUMBER_LONG', '转换-数字转长整型', 'TYPE_CONVERSION', '{"type":"NUMBER_NORMALIZE","numberType":"LONG"}', '[{"name":"numberType","label":"数字类型","type":"SELECT","required":true}]', 1, 'system', NOW(), 'system', NOW()),
    (40006, 'TYPE_NUMBER_DECIMAL', '转换-数字转高精度小数', 'TYPE_CONVERSION', '{"type":"NUMBER_NORMALIZE","numberType":"BIG_DECIMAL"}', '[{"name":"numberType","label":"数字类型","type":"SELECT","required":true}]', 1, 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE
    rule_name = VALUES(rule_name),
    rule_type = VALUES(rule_type),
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
