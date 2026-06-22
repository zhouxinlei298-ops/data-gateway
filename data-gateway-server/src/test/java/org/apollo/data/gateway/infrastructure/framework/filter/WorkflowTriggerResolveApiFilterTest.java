package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowIdempotentService;
import org.apollo.data.gateway.infrastructure.support.WorkflowIdempotentException;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeResolveService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowTriggerResult;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link WorkflowTriggerResolveApiFilter} 单元测试，重点验证异常路径幂等锁释放。
 *
 * @author zhouxinlei
 * @since 2026-06-22
 */
class WorkflowTriggerResolveApiFilterTest {

    @Test
    void shouldReleaseIdempotentLockWhenDownstreamThrows() {
        WorkflowRuntimeResolveService resolveService = mock(WorkflowRuntimeResolveService.class);
        WorkflowIdempotentService idempotentService = mock(WorkflowIdempotentService.class);
        WorkflowTriggerResolveApiFilter filter = new WorkflowTriggerResolveApiFilter(resolveService, idempotentService);

        ServerApiDataExchange exchange = mockExchange();
        when(resolveService.resolve(exchange)).thenReturn(null);
        // 模拟 resolve 已将新建实例上下文（含幂等锁）写入 attributes
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setNewInstance(true)
                .setIdempotentRedisKey("workflow:idempotent:tenant-1:wf-1:1:projectCode:P001");
        exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);
        when(idempotentService.releaseHeldLock(context)).thenAnswer(inv -> {
            context.setIdempotentRedisKey(null);
            return "workflow:idempotent:tenant-1:wf-1:1:projectCode:P001";
        });

        ApiFilterChain chain = mock(ApiFilterChain.class);
        RuntimeException mappingError = new RuntimeException("缺少必填字段: sectionsList.bondType");
        when(chain.filter(exchange)).thenReturn(Mono.error(mappingError));

        StepVerifier.create(filter.filter(exchange, chain))
                .expectError(RuntimeException.class)
                .verify();

        // 幂等锁必须被释放
        verify(idempotentService).releaseHeldLock(context);
        org.assertj.core.api.Assertions.assertThat(context.getIdempotentRedisKey()).isNull();
    }

    @Test
    void shouldNotReleaseLockWhenContextIsNull() {
        WorkflowRuntimeResolveService resolveService = mock(WorkflowRuntimeResolveService.class);
        WorkflowIdempotentService idempotentService = mock(WorkflowIdempotentService.class);
        WorkflowTriggerResolveApiFilter filter = new WorkflowTriggerResolveApiFilter(resolveService, idempotentService);

        ServerApiDataExchange exchange = mockExchange();
        when(resolveService.resolve(exchange)).thenReturn(null);

        ApiFilterChain chain = mock(ApiFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.error(new RuntimeException("boom")));

        StepVerifier.create(filter.filter(exchange, chain))
                .expectError()
                .verify();

        // 无工作流上下文时不应调用 release
        verify(idempotentService, never()).releaseHeldLock(any());
    }

    @Test
    void shouldNotReleaseLockWhenNotNewInstance() {
        WorkflowRuntimeResolveService resolveService = mock(WorkflowRuntimeResolveService.class);
        WorkflowIdempotentService idempotentService = mock(WorkflowIdempotentService.class);
        WorkflowTriggerResolveApiFilter filter = new WorkflowTriggerResolveApiFilter(resolveService, idempotentService);

        ServerApiDataExchange exchange = mockExchange();
        when(resolveService.resolve(exchange)).thenReturn(null);
        // 非新建实例（重复请求），不应释放锁
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setNewInstance(false)
                .setIdempotentRedisKey("some-key");
        exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);

        ApiFilterChain chain = mock(ApiFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.error(new RuntimeException("boom")));

        StepVerifier.create(filter.filter(exchange, chain))
                .expectError()
                .verify();

        verify(idempotentService).releaseHeldLock(context);
    }

    @Test
    void shouldThrowDetailedIdempotentExceptionWhenShortTermLockContention() {
        WorkflowRuntimeResolveService resolveService = mock(WorkflowRuntimeResolveService.class);
        WorkflowIdempotentService idempotentService = mock(WorkflowIdempotentService.class);
        WorkflowTriggerResolveApiFilter filter = new WorkflowTriggerResolveApiFilter(resolveService, idempotentService);

        ServerApiDataExchange exchange = mockExchange();
        WorkflowTriggerResult triggerResult = new WorkflowTriggerResult(
                "wf-creating",
                "projectCode",
                "P001",
                "Project A",
                "RUNNING",
                true,
                "model-start",
                "项目创建模型",
                "短期幂等锁已被其他请求抢占，请勿重复提交");
        when(resolveService.resolve(exchange)).thenReturn(triggerResult);

        ApiFilterChain chain = mock(ApiFilterChain.class);

        StepVerifier.create(filter.filter(exchange, chain))
                .expectErrorMatches(err -> err instanceof WorkflowIdempotentException
                        && err.getMessage().contains("项目创建模型")
                        && err.getMessage().contains("P001")
                        && err.getMessage().contains("短期幂等锁已被其他请求抢占")
                        && !err.getMessage().contains("projectCode")
                        && !err.getMessage().contains("工作流实例=")
                        && !err.getMessage().contains("状态="))
                .verify();

        // 并发抢占失败直接抛异常，不应进入链路
        verify(chain, never()).filter(any());
    }

    @Test
    void shouldContinueChainWhenShortTermLockAcquired() {
        WorkflowRuntimeResolveService resolveService = mock(WorkflowRuntimeResolveService.class);
        WorkflowIdempotentService idempotentService = mock(WorkflowIdempotentService.class);
        WorkflowTriggerResolveApiFilter filter = new WorkflowTriggerResolveApiFilter(resolveService, idempotentService);

        ServerApiDataExchange exchange = mockExchange();
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setNewInstance(true)
                .setIdempotentRedisKey("workflow:idempotent:lock-key")
                .setCurrentNode(new WorkflowTaskNode()
                        .setSourceModelCode("model-start")
                        .setSourceModelName("项目创建模型"))
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyValue("P001");
        exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);
        when(resolveService.resolve(exchange)).thenReturn(null);
        when(idempotentService.releaseHeldLock(context)).thenAnswer(inv -> {
            context.setIdempotentRedisKey(null);
            return "workflow:idempotent:lock-key";
        });

        ApiFilterChain chain = mock(ApiFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.just("processed"));

        StepVerifier.create(filter.filter(exchange, chain))
                .expectNext("processed")
                .verifyComplete();

        verify(chain).filter(exchange);
        verify(idempotentService).releaseHeldLock(context);
        org.assertj.core.api.Assertions.assertThat(context.getIdempotentRedisKey()).isNull();
    }

    @Test
    void shouldThrowIdempotentExceptionWhenExistingInstanceFound() {
        WorkflowRuntimeResolveService resolveService = mock(WorkflowRuntimeResolveService.class);
        WorkflowIdempotentService idempotentService = mock(WorkflowIdempotentService.class);
        WorkflowTriggerResolveApiFilter filter = new WorkflowTriggerResolveApiFilter(resolveService, idempotentService);

        ServerApiDataExchange exchange = mockExchange();
        // Mongo 查到已有实例：isNewInstance=false，不持有 idempotentRedisKey（null）
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setNewInstance(false)
                .setIdempotentRedisKey(null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);
        WorkflowTriggerResult triggerResult = new WorkflowTriggerResult(
                "wf-existing",
                "projectCode",
                "P001",
                "Project A",
                "RUNNING",
                true,
                "model-start",
                "项目创建模型",
                "工作流实例已存在，不允许重复触发开始节点");
        when(resolveService.resolve(exchange)).thenReturn(triggerResult);

        ApiFilterChain chain = mock(ApiFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain))
                .expectErrorMatches(err -> err instanceof WorkflowIdempotentException
                        && err.getMessage().contains("项目创建模型")
                        && err.getMessage().contains("P001")
                        && err.getMessage().contains("工作流实例已存在")
                        && !err.getMessage().contains("projectCode")
                        && !err.getMessage().contains("工作流实例=")
                        && !err.getMessage().contains("状态="))
                .verify();

        // 已有实例属于重复请求，直接抛幂等异常，避免重复 RPC 副作用
        verify(chain, never()).filter(any());
    }

    private ServerApiDataExchange mockExchange() {
        ServerApiDataExchange exchange = mock(ServerApiDataExchange.class);
        Map<String, Object> attributes = new HashMap<>();
        ApplicationAPIData appData = new ApplicationAPIData();
        attributes.put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA, appData);
        RequestDataParam requestDataParam = new RequestDataParam();
        requestDataParam.setCode("model-start");
        when(exchange.getRequestDataParam()).thenReturn(requestDataParam);
        when(exchange.getAttributes()).thenReturn(attributes);
        when(exchange.getAttribute(eq(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA))).thenReturn(appData);
        when(exchange.getAttribute(eq(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT)))
                .thenAnswer(inv -> attributes.get(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT));
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBody(Map.of("projectCode", "P001"));
        attributes.put(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY, bodyData);
        when(exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY)).thenReturn(bodyData);
        return exchange;
    }
}
