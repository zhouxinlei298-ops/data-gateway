-- V3 请求签名第一版：为当前签名配置增加密钥版本。
ALTER TABLE sys_application_signature
    ADD COLUMN key_version INT NOT NULL DEFAULT 1 COMMENT '签名密钥版本' AFTER algorithm_name;

-- V3 第一版不做密钥轮换与撤销，运行时只使用 sys_application_signature.app_secret。
-- 可选清理：如果已按早期版本创建多密钥表，确认无回滚需求后可手工执行：
-- DROP TABLE sys_application_signature_key;
