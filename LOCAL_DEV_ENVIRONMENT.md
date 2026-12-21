# 本地联调环境（data-gateway）

> 定位：本项目本地启动与联调的权威速查。跨项目全局记录见 `~/IdeaProjects/LOCAL_DEV_ENVIRONMENT.md`（不入库）；本文件随仓库演进，命令以本文件为准。
>
> 最后核对：2026-12-21（实测命令行启动成功：Nacos 鉴权凭据与 LOADBALANCE_ZONE 已验证；服务运行状态以全局记录「当前实测状态」为准）

## 拓扑与端口

| 组件 | 入口 | 说明 |
| --- | --- | --- |
| data-gateway-server（本项目主应用） | `http://127.0.0.1:8090/` | JDK 21 · Spring Boot 3.x，health `/actuator/health` |
| 配套前端 data-gateway-web | `http://localhost:5174/` | link 模式 Vite，代理 `/api` → `8090` |
| 本地 Nacos | `127.0.0.1:8848` | namespace `998b79c4-8597-47ac-851b-b459f2428ad6`（本地环境命名空间） |
| 中间件 | MySQL / MongoDB / Redis / RabbitMQ | 连接参数来自 Nacos 共享配置，不写入本文件 |

## 启动（JDK 21 + dev profile）

```bash
cd data-gateway/data-gateway-server
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
export NACOS_URL=127.0.0.1:8848
export NACOS_NAMESPACE=998b79c4-8597-47ac-851b-b459f2428ad6
export NACOS_USERNAME=nacos
export NACOS_PASSWORD=nacos
export LOADBALANCE_ZONE=dev
mvn -o spring-boot:run
```

启动硬性要求：

- `nacos.url` / `nacos.namespace` 无默认值，必须经环境变量（`NACOS_URL` / `NACOS_NAMESPACE`）或 IDE 运行配置注入；缺失时 Spring 上下文因非法 Nacos URI 直接失败。
- 本地 standalone Nacos 开启了鉴权：`NACOS_USERNAME=nacos` / `NACOS_PASSWORD=nacos` 与 `LOADBALANCE_ZONE=dev` 必须一并注入（与 IDE 运行配置一致，2026-12-21 实测）。缺失凭据时 `spring.config.import` 拉取报 `data-gateway-server-3.x.yaml does not exist`——这是 403 鉴权失败被包装成「不存在」，不要误判为配置缺失去重建配置。
- 本地 namespace 需存在 4 个配置（`spring.config.import` 逐项拉取）：`redis-3.x.yaml`、`rabbitmq-data-gateway.yaml`、`aliyun-sls-log.yaml`、`data-gateway-server-3.x.yaml`。
- 离线启动使用 `mvn -o`；不要在缺少依赖时随意联网更新依赖。
- 沙箱 / 受限写环境内启动参考全局教训：整体重定向 `-Duser.home`（如 `/private/tmp/data-gateway-home`，先建目录），避免 Nacos 客户端缓存与应用日志向 `~/nacos`、`~/logs` 周期写失败刷 WARN 全堆栈；启动后 60 秒两次采样日志增量，超过约 1MB/min 立即停服排查。

## 健康检查与端口

```bash
curl -sS http://127.0.0.1:8090/actuator/health   # {"status":"UP"}
lsof -nP -iTCP:8090 -sTCP:LISTEN
lsof -nP -iTCP:5174 -sTCP:LISTEN   # 配套前端
```

## 联调约定

- 功能开发与联调一律以本地环境契约启动：data-gateway-server `8090`（dev profile + 本地 Nacos）↔ `data-gateway-web` `5174`（link 模式，`pnpm dev`）。
- 服务启动后保持运行、交由用户验收；只有确认归属自己的进程才能停止或重启。
- 浏览器验收保持只读：不点击保存、删除、撤销、提交等写库操作；凭据只在登录页输入，MFA 触发时停止并由用户处理。
