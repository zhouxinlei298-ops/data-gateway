# T2 执行交接说明(2026-12-11 暂停,次日继续)

> 暂停原因:用户要求次日继续。当前 T2 阶段 A 完成 4/6 组,剩余 2 组 + 阶段 B + 敏感度分析 + 定参报告未做。

## 已完成(有效数据,results/matrix/)

容器上限已按用户 2026-12-11 批准放宽为 **3G**(compose mem_limit=3g);基线已按 3G 重跑并更新 reports/baseline.md。

**基线锚点(3G,零参数,c200 档)**:QPS 337.73,P99 1520.21ms,错误率 0。
基线四档:344.12/363.37/337.73/382.74 QPS,P99 459/699/1520/1601ms,零错误,RSS 峰值约 1.0G,cgroup peak 1148MB,无 OOM。

**阶段 A 已完成 4 组(并发 200,600s,均零错误)**:

| 组 | JVM 参数 | QPS | P99(ms) | 备注 |
| --- | --- | --- | --- | --- |
| A-heap50-pause100 | MaxRAMPercentage=50(堆1.5G) pause=100 | 353.18 | 1242.15 | |
| A-heap50-pause200 | MaxRAMPercentage=50 pause=200 | 214.51 | 2545.62 | 疑似受外部瞬时干扰,数据待复验(次日可选复跑) |
| A-heap60-pause100 | MaxRAMPercentage=60(堆1.8G) pause=100 | 373.85 | 1107.33 | |
| A-heap60-pause200 | MaxRAMPercentage=60 pause=200 | 373.93 | 1030.73 | 当前最优 |

中间信号:heap60(1.8G)两档优于 heap50(1.5G);pause100/200 在 heap60 上差异不显著(1030 vs 1107)。

## 未完成

1. 阶段 A 剩余:A-heap70-pause100、A-heap70-pause200(中断于第 5 组进行中,数据未产出);
2. 阶段 B:固定胜出堆档(当前倾向 heap60)跑 MaxDirectMemorySize{256m,512m} × Xss{1m,512k} 4 组;
3. 敏感度分析:胜出参数复跑 WireMock 延迟 50/200/1000ms 三档(set-wiremock-delay.sh);
4. 定参规则:RSS 硬约束(<3G 且无 OOM-kill)> P99 > QPS(下限=不劣于基线 337.73);
5. 产出 reports/jvm-tuning.md + 回填方案文档 4.1.1;完成后停下交用户评审,不得自行写入生产配置。

## 次日恢复步骤(全部已脚本化)

1. 启动环境(压测 compose 已于暂停时停止):
   cd data-gateway/loadtest/env && docker compose -f docker-compose.yaml up -d
2. 导入 Nacos 配置(derby 不持久):
   bash data-gateway/loadtest/scripts/bootstrap-nacos.sh 127.0.0.1:28488
3. 重启 server 使其读到配置:
   docker compose -f docker-compose.yaml restart server;等待 healthy
4. 冒烟:bash data-gateway/loadtest/scripts/smoke.sh(应 3/3 code=200)
5. 补跑阶段 A 剩余两组(手动 docker run 方式,见 run-matrix.sh 内 run_group 的等价命令,或直接重跑 run-matrix.sh stageA 后只取 heap70 两档数据;若重跑全阶段 A 需 ~72 分钟);
6. 阶段 B:bash data-gateway/loadtest/scripts/run-matrix.sh stageB 60(或按 heap70 胜出调整);
7. 敏感度:对胜出参数组依次 set-wiremock-delay.sh 50/200/1000 后复跑该组单档,结束后 set-wiremock-delay.sh baseline;
8. 汇总数据产出报告并回填方案文档。

## 环境注意事项

- WireMock 已加 --max-request-journal-entries 5000(防 journal 内存膨胀);矩阵脚本每组前自动重启 WireMock;
- 压测客户端 jar:loadtest/target(含 T1 改动 + T0 桥接修复,与基线口径一致);
- 用户环境服务(mysql_web/redis_web/nacos_standalone/mongodb/rabbitmq)属于用户,不可触碰;
- mvn 全量测试命令带环境属性(见 reports/t1-preexisting-test-failures.md)。

## 收尾记录(2026-12-11 晚)

- **T2 评审通过**:用户批准推荐参数(MaxRAMPercentage=60、pause=200、CodeCache 128m、ExitOnOOM,不设 direct/Xss);状态已更新至 jvm-tuning.md 与方案 v1.3;灰度注入由运维执行;
- **生产 Nacos 核查项关闭**:用户确认生产 data-gateway-server-3.x.yaml / aliyun-sls-log.yaml 无明显(mapper/MongoTemplate)debug 配置(T1 步骤 6);
- **仓库卫生**:凭据参数化——6 个脚本改从 loadtest.env(不入库)读取凭据,提供 loadtest.env.example 模板;02-seed.sql 的凭据行(签名密文/SM4 配置)拆分至 03-credentials-local.sql(不入库);.gitignore 追加 loadtest.env、03-credentials-local.sql、results/、env/server-jar/、target/、test-logs/;入库 dry-run 复核无凭据残留;
- 压测容器已于 2026-12-11 晚 docker compose down 清理(容器与网络删除,mysql 数据卷保留);次日恢复步骤见上文「次日恢复步骤」,区别仅在于:up 之后 nacos 为全新实例,必须先 bootstrap 再 restart server,最后跑 smoke 确认。
