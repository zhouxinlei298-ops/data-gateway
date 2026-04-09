# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目概述

这是 **Data Gateway（数据网关）** - 基于 Spring Boot 2.7.15 构建的多租户 API 网关和数据集成平台。提供 API 管理、数据转换、工作流执行和外部系统集成能力。

**核心领域概念：**
- **Application（应用）**: 表示租户应用，使用 appId/appSecret 认证
- **API（接口）**: RESTful API 定义，包含请求/响应字段映射
- **Order（订单）**: 基于工作流的数据处理执行实例
- **Transform Task（转换任务）**: 定时或触发的数据转换作业
- **Data Mapping（数据映射）**: 不同数据格式间的字段级映射

## 运行环境

- **JDK**: Java 8（Zulu 8）
- 编译和运行均基于 Java 8，不要使用 Java 17 编译

## 构建与开发命令

```bash
# 构建整个项目
mvn clean install

# 构建并打包 server 模块
mvn clean package -pl data-gateway-server

# 运行应用（默认端口: 8090）
cd data-gateway-server && mvn spring-boot:run

# 使用指定 profile 运行
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# 运行测试
mvn test

# 从数据库生成代码（使用 MyBatis Plus 生成器）
cd code-generator && mvn exec:java -Dexec.mainClass="org.apollo.data.gateway.generator.MybatisPlusGenerator"
```

## 架构设计

### 模块结构

```
data-gateway/
├── code-generator/        # MyBatis Plus 代码生成器
├── data-gateway-common/   # 共享实体、常量、异常
├── data-gateway-sdk/      # 外部客户端 SDK（基于 Retrofit）
└── data-gateway-server/   # 主 Spring Boot 应用
```

### DDD 分层架构（data-gateway-server 模块）

```
org.apollo.data.gateway/
├── interfaces/            # REST 控制器（API 入口）
│   └── controller/
├── application/           # 应用服务（用例编排）
│   └── service/          # 编排领域服务
├── domain/                # 核心业务逻辑
│   ├── convert/          # MapStruct 转换器（Entity ↔ DTO/VO）
│   ├── model/            # DTOs、VOs、领域模型
│   ├── repository/       # 仓储接口
│   └── service/          # 领域服务
└── infrastructure/        # 基础设施层
    ├── entity/           # MyBatis 实体（数据库表）
    ├── mapper/           # MyBatis Mapper
    ├── repository/       # 仓储实现
    └── framework/        # 自定义基础设施组件
```

**业务领域模块：**
- `api/`: API 定义与执行
- `application/`: 应用管理
- `mapping/`: 数据/字段映射
- `order/`: 工作流/订单处理
- `openapi/`: 外部 API 集成
- `system/`: 系统配置（用户、租户、字典）
- `task/`: 转换任务执行

### 技术栈

- **框架**: Spring Boot 2.7.15, Spring Cloud
- **服务发现**: Nacos（服务发现 + 配置中心）
- **数据库**: MySQL + MyBatis Plus, ShardingSphere 5.5.2
- **文档存储**: MongoDB（动态数据源）
- **弹性**: Sentinel（限流熔断）, Resilience4j（熔断器）
- **HTTP 客户端**: Retrofit（调用外部 API）
- **认证**: JWT（nimbus-jose-jwt 9.12.1）
- **监控**: Micrometer + Prometheus
- **对象映射**: MapStruct 1.4.2

## 代码生成

项目使用自定义 MyBatis Plus 生成器（`code-generator` 模块），可生成：

1. **Entity** → `infrastructure/entity/{module}/`
2. **Mapper** → `infrastructure/mapper/`
3. **Repository 接口** → `domain/repository/{module}/`
4. **Repository 实现** → `infrastructure/repository/{module}/`
5. **DTO/SaveDTO/UpdateDTO** → `domain/model/dto/{module}/`
6. **VO** → `domain/model/vo/{module}/`
7. **Convert (MapStruct)** → `domain/convert/`
8. **Application Service** → `application/service/{module}/`
9. **Domain Service** → `domain/service/{module}/`
10. **Controller** → `interfaces/controller/`

**模块代码**: 0=应用, 1=接口, 2=映射, 3=任务, 4=系统, 5=订单

## 重要模式与约定

### 多租户
- 所有表包含 `tenant_id` 用于租户隔离
- 使用 `@InterceptorIgnore(tenantLine = "true")` 跳过租户过滤
- 租户字段自动填充：`tenantId`、`createdAt`、`createdBy`、`updateTime`、`updateUser`

### 命名约定
- **表名**: 使用 `sys_` 前缀（如 `sys_application`）
- **Mapper**: `{Name}Mapper` 继承 `BaseMapper<Entity>`
- **Repository**: `{Name}Repository`（接口）、`{Name}RepositoryImpl`（实现）
- **Controller**: `{Name}Controller` 使用 `@RestController` 和 `@RequestMapping`

### 配置
- **激活 profile**: 通过 `bootstrap.yaml` 中的 `spring.profiles.active` 设置（默认: dev）
- **环境配置**: `bootstrap-{profile}.yaml` 文件
- **Nacos**: 共享配置 `redis.yaml`，按环境区分 namespace
- **MongoDB**: 动态数据源，主数据源为 `master`

### 资源过滤
- Maven 资源分隔符：`@`（非 `${}`）
- 证书文件（`.pem`、`.pfx`、`.p12`、`.jks`、`.key`）不会被过滤

## 测试

- 测试类命名遵循 `{ClassName}Test.java`
- 位于 `src/test/java/`
- 使用 `@SpringBootTest` 进行集成测试

## 通过 SDK 进行外部集成

`data-gateway-sdk` 模块提供 `ApiDockingClient`（基于 Retrofit），供外部系统：
- 通过 `/openapi/pushData` 或 `/openapi/V2/pushData` 推送数据
- 通过 `/sms/sendVerificationCode`、`/sms/sendMessage`、`/sms/sendBatchMessage` 发送短信

需要 `appId` 请求头和配置的 `platform.url`。
