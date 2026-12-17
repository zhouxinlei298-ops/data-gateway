# sparkzxl 签名密钥提供者生命周期收窄计划(F4 收窄)

> **文档定位**　类型:后续待实现计划(已完成评审立项,未排期) · 来源:性能优化 T3 安全评审 Q6 附带项(2026-12-12 批复:"接受;F4 本期不动,单独立项另排") · 状态:待排期 · 优先级建议:低-中(安全加固项,无功能风险)
> **关联**　[性能优化实施方案 4.2.1](./2026-12-10-performance-optimization-plan-zh.md) · [ADR-0001](../adr/0001-local-read-cache-consistency.md) · [T3 安全评审材料](../validation/performance-optimization-20261210/t3-credential-cache-security-review.md)(现状事实链 F4) · T3 骨架(已启用,与本计划解耦)

## 1. 背景与现状事实(F4,已逐行核实)

sparkzxl-signature-core 的 CompositeSignatureCredentialResolver 内部维护 providers 映射(accessKeyId:keyVersion → ByteArraySigningKeyProvider),按凭据缓存 HMAC 签名密钥提供者:

- ByteArraySigningKeyProvider 构造时 clone 并持有明文 secret 副本(供日期密钥派生);
- 该映射无 TTL、无上限:条目仅在两种时机移除——同 (AK,keyVersion) 解析失败(evict)或进程关闭(close());
- 改密/轮换后,旧版本的 provider 条目永久长驻(除非显式 revoke 恰好触发同键 miss);
- T3 凭据缓存启用后,本地另有 10s TTL 的私有副本(逐出清零),与本项目解耦——本计划只收窄 sparkzxl 侧的长驻。

安全属性:堆内存取证(heap dump)可见明文 secret;数量无界(每个被使用过的版本一条)。个人项目 AK 数量级下实际风险低,故本期未做、单独立项。

## 2. 目标

providers 中条目的生命周期与凭据生命周期一致:

1. 显式失效:吊销(revoke)/禁用时,对应 (AK,keyVersion) 条目立即清零移除;
2. TTL 封顶:条目最长驻留时间有界(建议与凭据缓存 TTL 同量级或更长,实施时定);
3. 容量上限:条目数有界(超限 LRU 清零),防多租户 AK 爆炸;
4. 行为不变:验签成功路径、防枚举 dummy 算法语义、VerificationCredential 每请求新建语义均不变。

## 3. 方案草案(实施时二选一或组合)

| 方案 | 内容 | 代价 |
| --- | --- | --- |
| A.sparkzxl 侧增强(推荐) | CompositeSignatureCredentialResolver 增加公开 invalidate(ak, keyVersion) 与可选条目 TTL/容量上限;data-gateway 侧在凭据缓存逐出/失效广播时联动调用 | 需改兄弟项目 spark-signature 并发版;data-gateway 升依赖 |
| B.data-gateway 侧兜底 | 不改库:利用现状同键解析失败即 evict 的语义,在吊销广播处理时对已知旧 (AK,版本) 主动发起一次 resolve 后置于失败态触发 evict | 语义绕(依赖失败路径),不解决 TTL 与容量无界;不推荐单独采用 |

方案 A 的联动点:T3 的 CredentialCacheEvictService 发布失效时,同时调用 resolver 的 invalidate(本机 + 广播订阅方联动),使 providers 与凭据缓存同窗口收窄。

## 4. 验收标准(实施时逐项)

- [ ] revoke/rotate 后,旧版本 providers 条目在承诺窗口内清零(反射断言副本字节全零);
- [ ] TTL/容量上限生效(单测 fake Ticker / 超限淘汰);
- [ ] 验签成功路径与防枚举语义回归不变(RequestSignatureVerifyExecutorTest、Sms 契约、架构守卫全绿);
- [ ] 本地压测 c200 一轮,QPS/P99/错误率相对启用前无回退(锚点:T2 胜出组 373.93/1030.73);
- [ ] sparkzxl 版本升级后 spark-signature 既有单测全绿。

## 5. 范围外

- 不修改验签算法、签名协议、加解密逻辑(仅生命周期管理);
- 不动 T3 凭据缓存(已启用,独立生命周期);
- 不涉及 nonce store 与 Redis 层缓存。

## 6. 触发条件

满足任一即建议排期:①批次二(T3 启用)生产运行稳定达到 2 周后做例行安全复核时;②出现多租户 AK 数量显著增长(容量无界开始有实际意义);③外部安全评估提出要求。
