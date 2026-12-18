# 后端文档索引

> **📌 文档定位**　类型：导航索引（后端模块）· 受众：后端开发与对接方 · 状态：活文档 · 真相源：代码（冲突时以代码为准）
>
> 本目录只保留**使用说明类**文档（接口契约、配置与接入指南）。实现机制、细节与原理类文档（ADR、实施计划、验证记录、架构图、执行链路说明等）已迁至仓库外 [`docs/data-gateway/`](../../docs/data-gateway/README.md)，不随本仓库分发。

## 接口契约（活文档）

- [`contract/mapping-field-save-contract.md`](./contract/mapping-field-save-contract.md) — 任务字段映射保存接口契约
- [`contract/openapi-v3-signature-encryption-protocol-zh.md`](./contract/openapi-v3-signature-encryption-protocol-zh.md) — OpenAPI V3 请求签名与加密协议

## 操作指南（活文档）

- [`operations/mongodb-config.md`](./operations/mongodb-config.md) — MongoDB 动态数据源配置
- [`operations/sdk-integration-zh.md`](./operations/sdk-integration-zh.md) — Data Gateway SDK 接入与配置指南

## 术语

- [`../GLOSSARY.md`](../GLOSSARY.md) — 领域术语表（数据面/管理面、读缓存模型、失效传播延迟、单飞等）

## 其他

- [`../sql/`](../sql/) — 建表与数据初始化 SQL 脚本（DDL/DML，独立于 docs）

## 上级与关联

- 后端总览：[`../README.md`](../README.md)
- 权威开发约定：[`../AGENTS.md`](../AGENTS.md)
- 服务端文档（实现机制与细节，仓库外）：[`../../docs/data-gateway/README.md`](../../docs/data-gateway/README.md)