# T3 凭据缓存安全评审材料(送审稿)

> **文档定位**　类型:安全评审送审材料 · 状态:**已批复通过(2026-12-12),T3 具备启用条件** · 日期:2026-12-12
> **骨架状态更新(2026-12-12)**:按"先写开关关闭态与单测骨架"授权,缓存组件/失效双通道/失败重验代码已落地仓库,开关 `data-gateway.performance.credential-cache.enabled` 骨架态默认 false(行为与现状直查逐字节一致,全量 649 项零新增失败实证);**评审通过后默认值已置 true 并通过启用态全量回归**。实施中发现任务书"复用 sparkzxl 已注册容器"前提不成立(bean 条件装配从不注册),已改为自建监听容器(语义不变),详见代码 GatewayPerformanceCacheConfiguration。
> **对应任务书**　[2026-12-10-performance-optimization-tasks.md](../../plans/2026-12-10-performance-optimization-tasks.md) T3 · 方案 4.2.1 · [ADR-0001](../../adr/0001-local-read-cache-consistency.md)
> **评审请求**　请安全侧重点确认第 4 节列出的 6 个问题;结论回传后 T3 方进入开发。

## 1. 背景与目标

V3/V4 验签每请求直查一次 `sys_application_signature` 并解密 secret(本地压测确认其为吞吐最大单一杠杆,方案 4.2.1)。T3 引入**验签凭据本地缓存**:Caffeine、`expireAfterWrite=10s`、`maximumSize=10000`、stats、removalListener 清零;`resolve()` 改 `cache.get(key, loader)` 单飞;失败回源重验;管理面变更双通道失效(Spring Event 本机 + Redis pub/sub 广播)+ 10s TTL 兜底;开关 `data-gateway.performance.credential-cache.enabled` 默认 true,关闭即回到现状直查路径。

**本评审的核心命题**:"removalListener 中 `Arrays.fill(secret, 0)` 清零 + 密钥材料驻留 10s"是否可接受。

## 2. 现状事实链(代码证据,评审基线)

T3 的安全增量必须在现状事实上评估。以下事实均已在当前代码逐行核实:

| # | 事实 | 证据 |
| --- | --- | --- |
| F1 | 现状每请求:查库 → AES-GCM 解密 → 构造快照 → **finally 立即清零解密产物** | `ApplicationSignatureCredentialSource.resolve()` L56-90(`Arrays.fill(secret, 0)` 于 L89) |
| F2 | `SignatureSecretMaterial` 构造时 **clone 独立副本**;`close()` 清零内部副本(AutoCloseable) | spark-signature-core `SignatureSecretMaterial` L26、L44-49 |
| F3 | 组合解析器每请求从快照再 clone 一次(`getBytes()`),build 完 **finally 清零该临时副本并 close 快照** | `CompositeSignatureCredentialResolver` L77-81、L92-118 |
| F4 | **现状已存在进程级明文密钥长驻**:HMAC 签名密钥提供者 `ByteArraySigningKeyProvider`(内部 clone 持有明文 secret)被组合解析器按 `ak:keyVersion` 缓存于 `providers` Map——**无 TTL、无上限、仅"同键解析失败 evict"或进程关闭才清零** | `CompositeSignatureCredentialResolver` L23、L84-90(evict)、L98-104(computeIfAbsent);`ByteArraySigningKeyProvider` L45(clone 持有) |
| F5 | 快照被返回给调用方后由解析器 **close**(Material 清零、closed=true)——即任何返回给 sparkzxl 的快照实例都是"一次性"的 | `CompositeSignatureCredentialResolver.resolve()` L80(`finally match.close()`) |
| F6 | 组合解析器由 Spring 装配,仅注入 `ApplicationSignatureCredentialSource` 一个来源 | `SignatureConfiguration` L67-69 |

**现状安全基线总结**:每个"被使用过"的 (AK,keyVersion) 的**明文 secret 副本已经在堆内长驻**(F4,进程级生命周期);请求级临时副本(F1/F3)均为即用即清零。改密/轮换后旧版本 provider 条目同样长驻(仅显式 revoke 触发同键 miss evict 时才清)。

## 3. 拟实施方案

### 3.1 缓存结构(落位 `infrastructure/framework/cache/`)

- **key**:`accessKeyId:keyVersion`(两者均经现状参数校验,非用户可控的任意串);
- **value**:自定义凭据持有者(描述符元数据 + **私有 secret 明文副本 byte[]**),**不缓存 `SignatureCredentialSnapshot` 实例本身**——依据 F5,快照返回即被 close,复用会失败;
- 命中路径:每次 `holder.secret.clone()` → 新建 `SignatureSecretMaterial` + `SignatureCredentialSnapshot` 交予 sparkzxl(临时副本由 F3 机制即用即清零,与现状逐请求副本语义一致);
- Caffeine:`expireAfterWrite=10s`(评审拍板)、`maximumSize=10000`、`recordStats`、**removalListener 对私有副本执行 `Arrays.fill(bytes, 0)`**(过期、显式逐出、LRU 容量逐出全覆盖);
- loading 单飞:`cache.get(key, loader)`(Caffeine 原子加载),**禁止 `getIfPresent`+手动回填**。

### 3.2 失败回源重验(pushData 零不一致约束下的补偿,方案 4.2.1 第 5 点)

- 验签失败(Spark `SignatureException` 翻译路径)且该凭据本次来自**缓存命中**时:逐出该 key → 回源 DB 重验一次(重验走现状直查路径,失败即拒绝,只重验一次、无循环);
- 验签成功不触发重验——吊销场景的残余窗口由失效通道封顶(见 3.3);
- 攻击面评估:现状**每个请求**(无论成败)都查库;T3 后仅"缓存命中且验签失败"的请求查库——失败驱动查询**严格少于现状**,不新增攻击面。

### 3.3 失效通道(改密自愈 + 吊销快速生效)

1. 管理面凭据变更点(`ApplicationSignatureService` 实现:`save`/`updateById`/`deleteById`/`issue`/`rotate`/`revoke`)事务提交后:发 Spring Event(本机逐出,亚秒级)+ Redis pub/sub `data-gateway:cache-evict` 广播(携带精确 key);
2. 订阅方:复用 sparkzxl-cache-starter **已注册的空闲 `RedisMessageListenerContainer`**(已核实 `com.github.sparkzxl.cache.RedisConfiguration#redisMessageListenerContainer` bean 存在,当前无任何 Listener 注册),收到广播后逐出本地 key(逐出即触发 removalListener 清零);
3. 10s TTL 兜底:广播丢失/订阅异常时,吊销凭据最长 10s 内仍可验签成功(评审已接受的残余窗口)。

### 3.4 开关与回退

`data-gateway.performance.credential-cache.enabled` 默认 true;关闭后 `resolve()` 直查库,**行为与现状逐字节一致**(含 F1 的 finally 清零),缓存组件保留但不被调用,已驻留条目随 TTL ≤10s 自然过期清零。

## 4. 需安全侧确认的问题(逐项给出拟采纳答案,请逐条批复)

| # | 问题 | 拟采纳答案 | 依据 |
| --- | --- | --- | --- |
| Q1 | 缓存明文 secret 副本驻留 10s(过期/逐出/容量淘汰均触发 `Arrays.fill` 清零)是否可接受? | 可接受 | 现状 F4 已存在**进程级永久**明文长驻;T3 副本生命周期反而缩短为 ≤10s 且有界(10000 条),净安全增量优于现状 |
| Q2 | 吊销残余窗口:广播正常亚秒级生效;广播丢失时 ≤10s(TTL 兜底)内旧实例仍接受已吊销凭据(验签成功不触发重验) | 已由 2026-12-10 评审拍板接受,本次为方案落地确认 | 方案 4.2.1、ADR-0001 |
| Q3 | 改密场景:旧密钥签名请求在缓存命中的实例上验签失败 → 逐出+回源重验成功,请求不失败(代价偶发一次查库) | 采纳 | 失败可见 + 可补偿;失败驱动查询严格少于现状每请求查库 |
| Q4 | 失败回源重验被恶意失败请求驱动的滥用放大(伪造签名请求 → 每次触发一次 DB 查询) | 不构成新增放大:现状每请求(含攻击请求)均查库,T3 后攻击请求同样触发查库,频度不高于现状;且 nonce 原子占位、时间窗校验前置 | F1 与方案 4.2.1 第 5 点 |
| Q5 | 缓存填充滥用:攻击者以随机 AK 请求 → loader 回源查不到 → 不缓存(null 不入库),无填充风险;真实 AK 池上限 10000 条,单条驻留约 100B 级(32B secret + 描述符),内存上界约 2-5MB | 可接受 | `cache.get` loader 返回 null 时 Caffeine 不缓存该键 |
| Q6 | 堆内存取证暴露:缓存副本与现状 F4 长驻副本同样可被 heap dump 观察;T3 不改变堆 dump 暴露面(现状已有明文),但副本份数从 1 份(provider)增为 2 份(provider + 10s 缓存) | 可接受;如安全侧要求,可在 T3 落地时**同步收窄 F4**:为 `providers` Map 增加与凭据生命周期一致的失效(本期不做,超出任务书范围,需安全侧明确要求后才列入) | F4 事实 + 任务书"不顺手重构"约束 |

## 5. 清零完整性自查清单(实施时逐项验证,供评审备案)

1. 缓存私有副本:removalListener `Arrays.fill` 覆盖全部移除路径(过期/显式逐出/容量淘汰/条目替换);
2. 命中路径临时副本:每次 clone 生成,由 sparkzxl F3 机制 close 清零(与现状一致);
3. loader 回源路径:保留现状 F1 finally 清零(解密产物即用即清,只留缓存副本);
4. 开关关闭:缓存不再被调用,存量条目 ≤10s 自然过期清零;
5. 单测覆盖:命中、miss 回源、并发 miss 单飞(只查库一次)、失败重验、逐出清零(断言副本字节全零)、开关关闭直查;改密场景请求不失败;吊销广播亚秒级拒绝;广播丢失 ≤10s 拒绝。

## 6. 评审结论栏(已批复,2026-12-12)

> **评审人说明**:个人独立项目,无独立安全团队,安全确认人 = 维护者本人(zhouxinlei)。批复方式:逐条问答(Q1-Q6 全部给出拟采纳答案与依据后当面批复),批复记录如下。

- **结论:☑ 通过(可按第 3 节实施)**
- Q1(明文副本驻留 10s,全路径清零):☑ 接受——现状 F4 已进程级永久长驻,T3 副本生命周期缩短为 ≤10s 且有界,净增量优于现状
- Q2(吊销残余窗口):☑ 10s(维持 2026-12-10 拍板;配置化,如需收紧改 ttlSeconds 即可)
- Q3(改密自愈/失败重验):☑ 采纳
- Q4(失败驱动查库频度论证):☑ 接受——严格少于现状每请求查库
- Q5(填充滥用):☑ 接受——null 不入库 + 10000 条上限
- Q6(dump 暴露面):☑ 接受;**Q6 附带项(F4 同步收窄):☑ 本期不做**,已立项待排期——[signature-provider-lifecycle-plan-zh](../../plans/2026-12-12-signature-provider-lifecycle-plan-zh.md)
- 评审人/日期:zhouxinlei(维护者,安全确认人)/2026-12-12
- **启用动作**:开关默认值已置 true(代码 `GatewayPerformanceProperties.CredentialCache.enabled`),启用态全量回归通过后随版本生效
