# 字段映射执行链路说明

> 类型：执行链路说明 · 受众：业务 / 产品 / 后端开发 · 状态：活文档 · 真相源：代码（冲突时以代码为准）
>
> 关联代码：
> - `MappingPlanExecutor`
> - `MappingPluginPipeline`
> - `MappingPluginResult`
> - `MappingTrace`

## 1. 这条链路解决什么问题

字段映射的目标，是把源请求数据转换成目标接口需要的请求数据。

业务上可以理解为：

1. 系统先拿到一份源请求数据。
2. 再读取已经配置好的字段映射计划。
3. 每个目标字段按照自己的映射模式和规则独立处理。
4. 所有字段处理完成后，统一组装成目标请求体。
5. 如需排查问题，可以查看每个字段实际走过哪些插件规则。

一句话概括：

```text
MappingPlanExecutor.execute 是正式映射链路；
MappingPlanExecutor.executeWithTrace 是同一条链路上额外带出字段追踪信息。
```

## 2. 数据映射架构全景图

这张图从更高层说明数据映射的整体架构：业务先配置映射规则，运行时网关在任务执行过程中加载配置、编译计划、执行插件，最后生成目标请求或目标响应。

```mermaid
flowchart TB
    subgraph A["配置阶段"]
        direction LR
        A1["配置字段映射"]
        A2["配置映射模式"]
        A3["配置规则模板或内联规则"]
        A4["配置值映射字典"]
    end

    subgraph B["配置存储"]
        direction LR
        B1["字段映射配置 FieldMapping"]
        B2["规则配置 MappingRule"]
        B3["规则模板 MappingRuleTemplate"]
        B4["值映射配置 ValueMapping"]
        B5["运行时配置集合"]
    end

    subgraph C["网关运行阶段"]
        direction LR
        C1["ApiFilter 责任链"]
        C2["转换任务 TransformTask"]
        C3["选择数据转换执行器"]
        C4["字段映射转换执行器"]
    end

    subgraph D["映射执行核心"]
        direction LR
        D1["加载字段映射配置"]
        D2["编译映射计划"]
        D3["执行映射计划"]
        D4["字段插件管线"]
    end

    subgraph E["插件能力"]
        direction LR
        E0["按需执行插件"]
        E1["映射模式插件"]
        E2["条件插件"]
        E3["默认值插件"]
        E4["组合插件"]
        E5["类型转换插件"]
        E6["插件执行完成"]
    end

    subgraph F["结果输出与观测"]
        direction LR
        F0["组装目标报文"]
        F1["目标请求或响应数据"]
        F2["字段执行结果"]
        F3["字段追踪信息"]
        F4["执行日志"]
    end

    A1 --> B1
    A2 --> B1
    A3 --> B2
    A3 --> B3
    A4 --> B4
    B1 --> B5
    B2 --> B5
    B3 --> B5
    B4 --> B5

    B5 --> C1
    C1 --> C2
    C2 --> C3
    C3 --> C4

    C4 --> D1
    B5 -.-> D1
    D1 --> D2
    D2 --> D3
    D3 --> D4

    D4 --> E0
    E0 --> E1
    E0 --> E2
    E0 --> E3
    E0 --> E4
    E0 --> E5
    E1 --> E6
    E2 --> E6
    E3 --> E6
    E4 --> E6
    E5 --> E6
    E6 --> F2
    F2 --> F0
    F0 --> F1
    F2 --> F3
    F2 --> F4

    classDef config fill:#dbeafe,stroke:#2563eb,stroke-width:1px,color:#0f172a;
    classDef store fill:#fef3c7,stroke:#d97706,stroke-width:1px,color:#0f172a;
    classDef runtime fill:#ede9fe,stroke:#7c3aed,stroke-width:1px,color:#0f172a;
    classDef core fill:#dcfce7,stroke:#16a34a,stroke-width:1px,color:#0f172a;
    classDef plugin fill:#ffe4e6,stroke:#e11d48,stroke-width:1px,color:#0f172a;
    classDef result fill:#e0f2fe,stroke:#0891b2,stroke-width:1px,color:#0f172a;
    classDef hub fill:#fdf2f8,stroke:#db2777,stroke-width:2px,color:#0f172a;

    class A1,A2,A3,A4 config;
    class B1,B2,B3,B4,B5 store;
    class C1,C2,C3,C4 runtime;
    class D1,D2,D3,D4 core;
    class E1,E2,E3,E4,E5 plugin;
    class E0,E6 hub;
    class F0,F1,F2,F3,F4 result;

    style A fill:#eff6ff,stroke:#93c5fd,stroke-width:1px,color:#1e3a8a;
    style B fill:#fffbeb,stroke:#fbbf24,stroke-width:1px,color:#78350f;
    style C fill:#f5f3ff,stroke:#a78bfa,stroke-width:1px,color:#4c1d95;
    style D fill:#f0fdf4,stroke:#86efac,stroke-width:1px,color:#14532d;
    style E fill:#fff1f2,stroke:#fda4af,stroke-width:1px,color:#881337;
    style F fill:#ecfeff,stroke:#67e8f9,stroke-width:1px,color:#164e63;
```

业务视角可以这样理解：

```text
配置阶段决定“要怎么映射”；
网关运行阶段决定“什么时候执行映射”；
映射执行核心决定“每个字段具体怎么得到结果”；
插件能力决定“字段值要不要判断、补齐、组合或转换”；
执行结果用于“调用目标接口”和“排查字段问题”。
```

## 3. 数据映射架构的关键分层

| 分层 | 主要职责 | 代表对象 |
|------|----------|----------|
| 配置层 | 保存业务配置的字段映射、规则和值映射字典 | `FieldMapping`、`MappingRule`、`ValueMapping` |
| 任务层 | 判断当前任务请求或响应是否需要转换 | `TransformTask` |
| 执行器层 | 根据转换类型选择字段映射或透传执行器 | `DataTransformExecutorFactory`、`DataTransformFieldMappingExecutor` |
| 计划层 | 把数据库配置编译成运行期可执行步骤 | `MappingPlanCompiler`、`CompiledMappingPlan`、`MappingFieldStep` |
| 管线层 | 按字段执行映射模式和规则插件 | `MappingPlanExecutor`、`MappingPluginPipeline` |
| 插件层 | 承载具体映射行为，支持后续扩展 | `MappingModePlugin`、`DefaultValuePlugin`、`TypeConversionPlugin` |
| 观测层 | 输出字段执行结果、追踪信息和日志 | `MappingPluginResult`、`MappingTrace` |

## 4. 整体执行链路

这张图用于说明一次完整映射是如何从源请求数据变成目标请求数据的。

```mermaid
flowchart TD
    A["源请求数据"] --> B["读取字段映射计划"]
    B --> C["识别请求体类型"]

    C -->|对象| D["逐个处理目标字段"]
    C -->|数组| D

    D --> E["执行字段映射规则"]
    E --> F["得到字段执行结果"]

    F --> G{"是否还有字段"}
    G -->|是| D
    G -->|否| H["组装目标请求体"]

    H --> I["输出目标请求数据"]

    F --> J["生成字段追踪信息"]
    J --> K["查看字段走过哪些插件规则"]
```

## 5. 单个字段内部怎么执行

每个目标字段都会进入同一套字段级管线。管线会先识别映射模式，再按需执行条件、取值、默认值、类型转换等规则。

```mermaid
flowchart TD
    A["开始处理一个目标字段"] --> B["识别映射模式"]
    B --> C["进入对应模式插件"]

    C --> D{"是否需要条件判断"}
    D -->|是| E["执行条件插件"]
    E --> F{"条件是否满足"}
    F -->|否| Z["跳过字段并记录原因"]

    D -->|否| G["获取候选值"]
    F -->|是| G

    G --> H{"候选值是否为空且配置默认值"}
    H -->|是| I["执行默认值插件"]
    H -->|否| J["保留当前值"]

    I --> K{"是否需要类型转换"}
    J --> K

    K -->|是| L["执行类型转换插件"]
    K -->|否| M["得到最终字段值"]

    L --> M
    M --> N["生成字段执行结果"]
    N --> O["用于组装目标报文"]
    N --> P["用于生成字段追踪"]
```

## 6. 映射模式如何影响字段处理

字段首先按 `MappingModeEnum` 归类。映射模式决定字段的取值来源，也决定哪些规则可以参与执行。

| 映射模式 | 业务含义 | 常见规则能力 |
|----------|----------|--------------|
| `SOURCE_VALUE` | 从源字段取值 | 默认值、类型转换 |
| `STATIC_VALUE` | 使用固定值 | 类型转换 |
| `VALUE_MAPPING` | 根据值映射字典转换 | 值映射 |
| `ADVANCED` | 高级规则处理 | 条件、组合、默认值、类型转换 |

业务人员可以这样理解：

```text
映射模式决定“这个字段的值从哪里来”；
规则插件决定“这个值要不要判断、补齐、组合或转换”。
```

## 7. 字段执行后会留下什么

每个字段执行完后，会产生一份字段执行结果。

它至少能回答这些问题：

| 问题 | 说明 |
|------|------|
| 源值是什么 | 字段从源请求中读取到的值 |
| 最终值是什么 | 经过规则处理后写入目标报文的值 |
| 是否跳过 | 条件不满足或字段缺失时可能跳过 |
| 为什么跳过 | 记录跳过原因，例如条件不满足 |
| 走过哪些插件 | 记录本字段实际执行过的插件名称 |

其中“走过哪些插件”是排查问题的关键。例如：

```text
plugins=[SourceValueMappingModePlugin, DateFormatTypeConversionPlugin]
```

表示该字段先按“源值映射模式”取值，然后执行了“日期格式类型转换”。

## 8. execute 和 executeWithTrace 的区别

| 方法 | 用途 | 返回内容 |
|------|------|----------|
| `execute` | 正式执行字段映射 | 目标请求体 |
| `executeWithTrace` | 预览、排查、联调 | 目标请求体 + 字段追踪列表 |

两者走的是同一条字段执行链路，不会因为追踪而重新执行一遍插件。

```mermaid
flowchart LR
    A["executeCore"] --> B["执行字段插件管线"]
    B --> C["字段执行结果列表"]
    C --> D["组装目标请求体"]
    C --> E["生成字段追踪"]
```

## 9. 排查问题时怎么看

如果业务反馈“某个字段值不对”，建议按下面顺序排查：

1. 看字段是否进入了正确的映射模式。
2. 看字段是否被条件规则跳过。
3. 看源值是否为空。
4. 看默认值是否生效。
5. 看值映射或类型转换是否执行。
6. 看 `pluginNames` 中实际执行过哪些插件。

典型日志格式：

```text
字段映射插件执行: targetFieldCode=businessDate, sourceFieldPath=/businessDate, mappingMode=SOURCE_VALUE, plugins=[SourceValueMappingModePlugin, DateFormatTypeConversionPlugin], skipped=false, skipReason=null
```

这条日志表示：

| 信息 | 含义 |
|------|------|
| `targetFieldCode=businessDate` | 当前处理的目标字段是 `businessDate` |
| `sourceFieldPath=/businessDate` | 源字段路径是 `/businessDate` |
| `mappingMode=SOURCE_VALUE` | 字段按源值模式取值 |
| `plugins=[...]` | 本次实际执行的插件列表 |
| `skipped=false` | 字段没有被跳过 |
| `skipReason=null` | 没有跳过原因 |

## 10. 设计收益

这套执行链路的核心收益是：字段映射、规则执行、结果组装、问题追踪各自有清晰边界。

| 能力 | 收益 |
|------|------|
| 统一执行入口 | 所有字段都从 `MappingPlanExecutor` 进入，链路稳定 |
| 插件化扩展 | 新增规则时优先新增插件，不需要大面积修改主流程 |
| 字段级追踪 | 能看到每个字段实际走过哪些插件规则 |
| 执行与追踪复用 | `executeWithTrace` 复用同一次执行结果，不重复执行插件 |
| 业务可解释 | 日志和 Trace 能直接说明字段为什么得到当前结果 |
