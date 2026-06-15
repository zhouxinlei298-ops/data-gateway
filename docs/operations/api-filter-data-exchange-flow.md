# ApiFilter 数据交换执行链路说明

> 类型：执行链路说明 · 受众：业务 / 产品 / 后端开发 · 状态：活文档 · 真相源：代码（冲突时以代码为准）
>
> 关联代码：
> - `FilteringApiDataHandler`
> - `DefaultApiFilterChain`
> - `ServerApiDataExchange`
> - `SortedApiEnum`
> - `GatewayConstant`

## 1. 这条链路解决什么问题

`ApiFilter` 链路负责把一次外部请求转换为一次或多次目标应用调用，并把目标响应再转换为网关最终返回结果。

它的核心不是某一个过滤器，而是：

```text
有序 ApiFilter 责任链 + ServerApiDataExchange 数据交换上下文
```

每个过滤器只负责当前阶段的处理，并通过 `ServerApiDataExchange.attributes` 把中间数据交给后续过滤器。

## 2. 架构流程全景图

![ApiFilter 数据交换架构全景图](../assets/data-gateway-architecture-overview.svg)

业务视角可以这样理解：

```text
入口编排决定过滤器按什么顺序执行；
请求侧过滤器负责校验、解析、解密和结构化；
Exchange 数据交换区承载各阶段中间结果；
转换任务阶段生成目标请求并调用目标应用；
响应处理阶段生成最终返回；
观测和清理阶段异步记录运行数据并释放请求上下文。
```

## 3. 过滤器执行顺序

过滤器按 `SortedApiEnum` 的 order 从小到大执行。

| 顺序 | 过滤器 | 主要职责 |
|------|--------|----------|
| 1 | `IpAccessValidationApiFilter` | 校验客户端 IP 是否允许访问 |
| 2 | `RequestApplicationApiFilter` | 解析并校验源应用和 API 信息 |
| 3 | `RequestDataDecryptApiFilter` | 解密源请求数据 |
| 4 | `RequestDataSchemaMappingApiFilter` | 按源 API Schema 结构化请求体 |
| 5 | `TransformTaskInstanceCreateApiFilter` | 查询转换任务，执行请求转换，生成任务实例和目标请求 |
| 6 | `TransformTaskInstanceRpcApiFilter` | 并行调用目标应用，写回批量调用结果和任务日志 |
| 7 | `TransformTaskInstancePersistFilter` | 异步投递任务实例和任务日志 |
| 8 | `TransformTaskInstanceRpcResponseDataFilter` | 校验并提取成功的目标响应数据 |
| 9 | `TransformTaskInstanceRpcResponseHandleApiFilter` | 响应解密、响应字段映射、响应重加密，并终止链路 |

## 4. ServerApiDataExchange 的作用

`ServerApiDataExchange` 是单次请求内的共享上下文，主要承载三类数据：

| 类型 | 代表数据 |
|------|----------|
| 原始入口数据 | `ServerHttpRequest`、`ServerHttpResponse`、`RequestDataParam` |
| 过滤器中间结果 | 源应用 API 数据、解密请求体、Schema 请求体、任务实例、目标调用上下文 |
| 运行观测数据 | 批量 RPC 结果、任务响应数据、任务日志、请求级缓存 |

链路结束后，`FilteringApiDataHandler` 会在 `doFinally` 中清理 `attributes` 和注册的请求级资源。

## 5. 关键设计点

| 设计点 | 说明 |
|--------|------|
| 有序责任链 | 过滤器只关心当前阶段，顺序由 `SortedApiEnum` 控制 |
| 共享 Exchange | 所有阶段通过 `ServerApiDataExchange.attributes` 传递上下文 |
| 请求/响应分段 | 请求侧负责准备目标调用，响应侧负责处理目标结果 |
| 异步观测 | 任务实例、任务日志、每日统计与主响应解耦 |
| 终端过滤器 | `TransformTaskInstanceRpcResponseHandleApiFilter` 不再调用 `chain.filter`，直接返回最终响应 |

