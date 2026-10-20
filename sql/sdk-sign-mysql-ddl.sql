-- V3 请求签名第一版：为当前签名配置增加密钥版本。
ALTER TABLE sys_application_signature
    ADD COLUMN key_version INT NOT NULL DEFAULT 1 COMMENT '签名密钥版本' AFTER algorithm_name;
