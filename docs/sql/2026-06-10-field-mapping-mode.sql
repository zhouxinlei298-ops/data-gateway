ALTER TABLE sys_field_mapping
    ADD COLUMN mapping_mode varchar(32) NOT NULL DEFAULT 'SOURCE_VALUE' COMMENT '字段映射取值模式：SOURCE_VALUE、STATIC_VALUE、VALUE_MAPPING、ADVANCED' AFTER target_field_id,
    ADD COLUMN static_value varchar(512) NULL COMMENT '固定值映射取值' AFTER mapping_mode,
    ADD COLUMN transform_expr text NULL COMMENT '转换表达式/扩展映射规则JSON' AFTER static_value;

UPDATE sys_field_mapping
SET mapping_mode = 'SOURCE_VALUE'
WHERE mapping_mode IS NULL OR mapping_mode = '';
