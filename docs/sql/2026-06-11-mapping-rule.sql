CREATE TABLE sys_mapping_rule (
    id bigint NOT NULL COMMENT '主键ID',
    rule_code varchar(64) NOT NULL COMMENT '规则编码',
    rule_name varchar(128) NOT NULL COMMENT '规则名称',
    rule_type varchar(32) NOT NULL COMMENT '规则类型：DEFAULT、CONDITION、COMPOSE、TYPE_CONVERSION',
    rule_config text NOT NULL COMMENT '规则配置JSON',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    created_by varchar(64) NULL COMMENT '创建人',
    created_at datetime NULL COMMENT '创建时间',
    updated_by varchar(64) NULL COMMENT '更新人',
    updated_at datetime NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_rule_code (rule_code)
) COMMENT='映射通用规则表';

INSERT INTO sys_mapping_rule (id, rule_code, rule_name, rule_type, rule_config, status, created_by, created_at, updated_by, updated_at)
VALUES
    (10001, 'DEFAULT_STATIC_EMPTY', '默认值-空字符串', 'DEFAULT', '{"type":"STATIC","value":""}', 1, 'system', NOW(), 'system', NOW()),
    (10002, 'DEFAULT_STATIC_UNKNOWN', '默认值-UNKNOWN', 'DEFAULT', '{"type":"STATIC","value":"UNKNOWN"}', 1, 'system', NOW(), 'system', NOW()),
    (10003, 'DEFAULT_CURRENT_DATETIME', '默认值-当前时间', 'DEFAULT', '{"type":"EXPRESSION","expression":"now(''yyyy-MM-dd HH:mm:ss'')"}', 1, 'system', NOW(), 'system', NOW()),
    (10004, 'DEFAULT_UUID', '默认值-UUID', 'DEFAULT', '{"type":"EXPRESSION","expression":"uuid()"}', 1, 'system', NOW(), 'system', NOW()),
    (20001, 'CONDITION_SOURCE_EQ_PAID', '条件-源字段等于PAID', 'CONDITION', '{"leftPath":"${sourceFieldPath}","operator":"EQ","rightValue":"PAID"}', 1, 'system', NOW(), 'system', NOW()),
    (20002, 'CONDITION_SOURCE_NOT_EMPTY', '条件-源字段非空', 'CONDITION', '{"leftPath":"${sourceFieldPath}","operator":"NOT_EMPTY"}', 1, 'system', NOW(), 'system', NOW()),
    (30001, 'COMPOSE_FULL_NAME', '合成-姓名拼接', 'COMPOSE', '{"type":"TEMPLATE","sourceFieldPaths":["${sourceFieldPaths}"],"template":"${firstName} ${lastName}"}', 1, 'system', NOW(), 'system', NOW()),
    (40001, 'TYPE_DATE_YYYYMMDD_TO_DATE', '转换-日期yyyyMMdd转yyyy-MM-dd', 'TYPE_CONVERSION', '{"type":"DATE_FORMAT","sourcePattern":"yyyyMMdd","targetPattern":"yyyy-MM-dd"}', 1, 'system', NOW(), 'system', NOW()),
    (40002, 'TYPE_DATETIME_COMPACT_TO_STANDARD', '转换-时间yyyyMMddHHmmss转标准时间', 'TYPE_CONVERSION', '{"type":"DATE_FORMAT","sourcePattern":"yyyyMMddHHmmss","targetPattern":"yyyy-MM-dd HH:mm:ss"}', 1, 'system', NOW(), 'system', NOW()),
    (40003, 'TYPE_DECIMAL_SCALE_2', '转换-金额保留2位', 'TYPE_CONVERSION', '{"type":"DECIMAL_SCALE","scale":2,"roundingMode":"HALF_UP"}', 1, 'system', NOW(), 'system', NOW()),
    (40004, 'TYPE_BOOLEAN_NORMALIZE', '转换-布尔值标准化', 'TYPE_CONVERSION', '{"type":"BOOLEAN_NORMALIZE","trueValues":["true","1","y","yes","是"],"falseValues":["false","0","n","no","否"]}', 1, 'system', NOW(), 'system', NOW()),
    (40005, 'TYPE_NUMBER_LONG', '转换-数字转长整型', 'TYPE_CONVERSION', '{"type":"NUMBER_NORMALIZE","numberType":"LONG"}', 1, 'system', NOW(), 'system', NOW()),
    (40006, 'TYPE_NUMBER_DECIMAL', '转换-数字转高精度小数', 'TYPE_CONVERSION', '{"type":"NUMBER_NORMALIZE","numberType":"BIG_DECIMAL"}', 1, 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE
    rule_name = VALUES(rule_name),
    rule_type = VALUES(rule_type),
    rule_config = VALUES(rule_config),
    status = VALUES(status),
    updated_by = VALUES(updated_by),
    updated_at = NOW();

ALTER TABLE sys_field_mapping
    ADD COLUMN default_rule_id bigint NULL COMMENT '默认值规则ID' AFTER value_mapping_id,
    ADD COLUMN condition_rule_id bigint NULL COMMENT '条件映射规则ID' AFTER default_rule_id,
    ADD COLUMN compose_rule_id bigint NULL COMMENT '字段合成规则ID' AFTER condition_rule_id,
    ADD COLUMN type_conversion_rule_id bigint NULL COMMENT '类型转换规则ID' AFTER compose_rule_id;
