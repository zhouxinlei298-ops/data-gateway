# T1 验收:全量测试失败项的存量性质对照(留痕)

> **结论**　`mvn test` 全量 611 项中 10 项未通过,经 git stash 对照验证,**全部为存量失败/环境性失败,与 T1 改动无关**。

## 对照方法

1. 保留 T1 改动跑全量:611 tests,8 failures + 2 errors;
2. `git stash push -u`(暂存 T1 全部改动,回到改动前代码);
3. 对同批失败测试类复跑:**失败清单与失败数完全一致**;
4. `git stash pop` 恢复 T1 改动。

## 对照数据

| 测试类 | T1 改动后 | 干净基线(无 T1 改动) |
| --- | --- | --- |
| MappingPlanExecutorTest | 3 failures | 3 failures |
| RpcRequestDataSchemaMappingApiFilterTest | 1 failure(NPE: dataSchemaDefinitionResolver null) | 1 failure(同 NPE) |
| OpenApiDataContractTest | 1 error(NoSuchMethod pushDataV3——测试期望与统一入口 exchangeData 不符) | 1 error(同) |
| TransformTaskServiceImplTest | 4 failures | 4 failures |
| ApiRequestFieldServiceImplTest.updateById | 1 error(Spring 上下文加载失败) | 环境性:Docker/Nacos 停止期间无法起上下文,恢复后复验 |

## 与 T1 相关的验证(全部通过)

| 测试 | 结果 |
| --- | --- |
| SensitiveDataMaskerTest(新增,手机号/密码/token 掩码) | 6/6 通过 |
| ApiFilterImplementationArchitectureTest(含 orderFeatureCodeHasBeenRemoved 守卫) | 20/20 通过 |
| 全量其余 601 项 | 与基线一致,无新增失败 |

## 环境性失败说明(已解决)

Docker 恢复后,带环境属性复跑全量(2026-12-11 15:02):

```text
-Dnacos.url=127.0.0.1:8848 -Dnacos.namespace=<本地环境namespace>
-Dnacos.username=nacos -Dnacos.password=nacos
-Dlogging.file.path=data-gateway/loadtest/test-logs
```

**最终口径:611 tests,8 failures + 1 error,全部为上表所列存量失败**(ApiRequestFieldServiceImplTest 上下文错误已消除;CLAUDE.md 已注明 nacos.url 未设置时的上下文失败属环境配置问题)。T1 改动无任何新增失败。

> 存量失败 9 项的修复超出 T1 范围(T1 禁止顺手重构无关代码),清单交由维护者另行决策。
