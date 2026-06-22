package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowIdempotentService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeResolveService;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.eq;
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

        ApiFilterChain chain = mock(ApiFilterChain.class);
        RuntimeException mappingError = new RuntimeException("缺少必填字段: sectionsList.bondType");
        when(chain.filter(exchange)).thenReturn(Mono.error(mappingError));

        StepVerifier.create(filter.filter(exchange, chain))
                .expectError(RuntimeException.class)
                .verify();

        // 幂等锁必须被释放
        verify(idempotentService).release("workflow:idempotent:tenant-1:wf-1:1:projectCode:P001");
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
        verify(idempotentService, never()).release(any());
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

        verify(idempotentService, never()).release(any());
    }

    @Test
    void shouldContinueChainOnDuplicate() {
        WorkflowRuntimeResolveService resolveService = mock(WorkflowRuntimeResolveService.class);
        WorkflowIdempotentService idempotentService = mock(WorkflowIdempotentService.class);
        WorkflowTriggerResolveApiFilter filter = new WorkflowTriggerResolveApiFilter(resolveService, idempotentService);

        ServerApiDataExchange exchange = mockExchange();
        when(resolveService.resolve(exchange)).thenReturn(null);

        ApiFilterChain chain = mock(ApiFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        // DUPLICATE 不再短路，继续走过滤器链由后续过滤器通过 context.duplicate 判断跳过
        verify(chain).filter(any());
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
