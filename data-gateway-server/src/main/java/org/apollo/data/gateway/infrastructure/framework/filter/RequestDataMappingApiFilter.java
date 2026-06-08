package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.lang.Opt;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.Request;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.core.support.ArgumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * 请求数据映射过滤器，链路中第四个执行的过滤器，负责应用Schema验证和转换请求数据。
 * <p>
 * 该过滤器从 {@link ServerApiDataExchange} 属性上下文中获取前置过滤器存入的
 * 应用API数据和已解密的请求体，执行以下处理流程：
 * <ol>
 *   <li>获取并验证应用API数据和请求数据是否完整</li>
 *   <li>将请求体JSON解析为 {@code Map<String, Object>} 结构</li>
 *   <li>将解析后的原始数据存入上下文供后续日志或回溯使用</li>
 *   <li>根据API配置的Schema定义通过 {@link DataSchemaDefinitionResolver} 验证字段类型和格式</li>
 *   <li>将经过Schema验证和转换后的数据更新到交换上下文</li>
 * </ol>
 * <p>
 * 由于Schema解析和验证为同步CPU密集型操作，本过滤器通过 {@link ApiFilterExecutionSupport#runBlocking}
 * 切换到 {@code boundedElastic} 线程池执行。
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 * @see DataSchemaDefinitionResolver
 * @see RequestBodyDataResolver
 * @see org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum#REQUEST_DATA_MAPPING_FILTER
 */
@Slf4j
@Component
public class RequestDataMappingApiFilter implements ApiFilter, Ordered {

    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;

    /**
     * 执行请求数据映射逻辑：获取已解密的请求体，应用Schema定义进行字段验证和类型转换，
     * 将处理后的数据更新到交换上下文，然后继续执行后续过滤器。
     *
     * @param exchange 服务端API数据交换对象，包含前置过滤器存入的应用API数据和请求数据
     * @param chain    过滤器链，用于将请求传递给下一个过滤器
     * @return {@code Mono<Object>} Schema验证和转换完成后继续链路执行的结果
     */
    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return ApiFilterExecutionSupport.runBlocking(() -> applySchemaValidationAndConversion(exchange))
                .then(Mono.defer(() -> chain.filter(exchange)));
    }

    /**
     * 应用Schema验证和转换请求数据。
     * <p>
     * 从交换上下文中获取应用API数据和请求体，解析JSON为Map结构，
     * 然后通过Schema定义进行字段验证和类型转换，最后更新交换上下文中的请求体。
     *
     * @param exchange 服务端API数据交换对象，包含请求参数和属性上下文
     */
    private void applySchemaValidationAndConversion(ServerApiDataExchange exchange) {
        // 获取并验证请求数据
        ApplicationAPIData applicationApiData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
        Request request = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        ArgumentAssert.notNull(applicationApiData, "API请求上下文数据不能为空");
        ArgumentAssert.notNull(request, "API请求体数据不能为空");

        // 获取请求体和Schema定义
        RequestBodyData requestBodyData = request.getBody();
        ArgumentAssert.notNull(requestBodyData, "请求体不能为空");

        String requestDataSchemaDefinition = Opt.ofNullable(applicationApiData)
                .map(ApplicationAPIData::getApi)
                .map(Api::getRequestDataDefinition)
                .orElse("");

        // 解析JSON并存储原始数据
        Map<String, Object> data = parseRequestBody(requestBodyData);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY, data);

        // 应用Schema验证和转换
        RequestBodyData processedBodyData = processRequestBody(requestDataSchemaDefinition, data);
        request.setBody(processedBodyData);

        // 更新请求数据并继续过滤器链
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, request);
    }

    /**
     * 解析请求体JSON字符串为Map。
     * <p>
     * 将 {@link RequestBodyData} 中的JSON字符串解析为 {@code Map<String, Object>} 结构，
     * 解析失败时抛出 {@link ArgumentException}。
     *
     * @param requestBodyData 请求Body数据，包含待解析的JSON字符串
     * @return 解析后的键值对Map结构
     * @throws ArgumentException 当JSON解析失败时抛出
     */
    private Map<String, Object> parseRequestBody(RequestBodyData requestBodyData) {
        try {
            return RequestBodyDataResolver.convertBodyToMap(requestBodyData);
        } catch (Exception e) {
            throw new ArgumentException("请求体JSON解析失败: " + e.getMessage(), e);
        }
    }

    /**
     * 处理请求体数据，应用Schema定义并验证。
     * <p>
     * 通过 {@link DataSchemaDefinitionResolver} 根据Schema定义对请求数据进行字段验证和类型转换，
     * 返回处理后的 {@link RequestBodyData}。
     *
     * @param requestDataSchemaDefinition 请求数据的Schema定义字符串，描述字段类型和格式约束
     * @param data                        待处理的请求数据键值对
     * @return 经过Schema验证和类型转换后的请求Body数据
     */
    private RequestBodyData processRequestBody(String requestDataSchemaDefinition, Map<String, Object> data) {
        RequestBodyData bodyData = dataSchemaDefinitionResolver.resolver2RequestData(requestDataSchemaDefinition, data);
        ArgumentAssert.notNull(bodyData, "处理后的请求体不能为空");
        Object body = bodyData.getBody();
        ArgumentAssert.notNull(body, "处理后的请求体不能为空");
        return bodyData;
    }

    /**
     * 获取过滤器的执行顺序值。
     * <p>
     * 返回 {@link SortedApiEnum#REQUEST_DATA_MAPPING_FILTER} 对应的顺序值，
     * 确保本过滤器在请求数据解密之后执行。
     *
     * @return 过滤器执行顺序值
     */
    @Override
    public int getOrder() {
        return SortedApiEnum.REQUEST_DATA_MAPPING_FILTER.getOrder();
    }
}
