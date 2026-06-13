ALTER TABLE sys_field_mapping
    ADD COLUMN mapping_mode varchar(32) NOT NULL DEFAULT 'SOURCE_VALUE' COMMENT '字段映射取值模式：SOURCE_VALUE、STATIC_VALUE、VALUE_MAPPING、ADVANCED' AFTER target_field_id,
    ADD COLUMN static_value varchar(512) NULL COMMENT '固定值映射取值' AFTER mapping_mode,
    ADD COLUMN transform_expr text NULL COMMENT '转换表达式/扩展映射规则JSON' AFTER static_value;

UPDATE sys_field_mapping
SET mapping_mode = 'SOURCE_VALUE'
WHERE mapping_mode IS NULL OR mapping_mode = '';

ALTER TABLE sys_field_mapping
    ADD COLUMN value_mapping_id bigint NULL COMMENT '值映射规则ID' AFTER static_value;

-- 一次性兼容迁移：旧版本 value_mapping_id 曾配置在 sys_api_request_field 上。
-- 当前设计中值映射归属于 sys_field_mapping，API 字段定义表不再保存 value_mapping_id。
UPDATE sys_field_mapping fm
    JOIN sys_api_request_field arf ON arf.id = fm.target_field_id
SET fm.value_mapping_id = arf.value_mapping_id,
    fm.mapping_mode = 'VALUE_MAPPING'
WHERE arf.value_mapping_id IS NOT NULL;

UPDATE sys_field_mapping fm
    JOIN sys_api_request_field arf ON arf.id = fm.target_field_id
    SET fm.static_value = arf.default_value,
        fm.mapping_mode = 'STATIC_VALUE'
WHERE arf.default_value IS NOT NULL;

ALTER TABLE sys_api_request_field
    DROP COLUMN value_mapping_id;
