CREATE TABLE sys_mapping_rule_template (
    id bigint NOT NULL COMMENT '主键ID',
    template_code varchar(100) NOT NULL COMMENT '模板编码',
    template_name varchar(100) NOT NULL COMMENT '模板名称',
    rule_type varchar(50) NOT NULL COMMENT '规则类型：DEFAULT/CONDITION/COMPOSE/TYPE_CONVERSION',
    rule_config text NOT NULL COMMENT '规则配置JSON，支持 ${参数名} 占位符',
    template_params text NULL COMMENT '模板参数JSON数组',
    sort int NOT NULL DEFAULT 0 COMMENT '排序',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：1启用，0禁用',
    remark varchar(500) NULL COMMENT '备注',
    created_by varchar(64) NULL COMMENT '创建人',
    created_at datetime NULL COMMENT '创建时间',
    updated_by varchar(64) NULL COMMENT '更新人',
    updated_at datetime NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_mapping_rule_template_code (template_code),
    KEY idx_mapping_rule_template_type_status_sort (rule_type, status, sort)
) COMMENT='映射规则模板表';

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
