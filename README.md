# Data Gateway

数据网关一体化项目，包含服务端与管理前端。

## 项目结构

```text
data-gateway/
  code-generator/        代码生成模块
  data-gateway-common/   公共模块
  data-gateway-server/   服务端应用
  data-gateway-sdk/      SDK 模块
  data-gateway-web/      Vue 3 管理前端
  docs/                  SQL、计划和设计文档
```

## 服务端

```bash
mvn test
mvn -pl data-gateway-server -am spring-boot:run
```

## 前端

```bash
cd data-gateway-web
pnpm install
pnpm run dev
```

开发环境前端默认使用 `VITE_APP_BASE_API=/api`，并由 Vite 代理到本地服务端。
