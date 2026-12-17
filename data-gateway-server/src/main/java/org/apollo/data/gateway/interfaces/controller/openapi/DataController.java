package org.apollo.data.gateway.interfaces.controller.openapi;


import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.openapi.RequestAPIService;
import org.apollo.data.gateway.domain.model.dto.openapi.OpenApiDataRequest;
import org.apollo.data.gateway.infrastructure.framework.web.ServletServerHttpRequestAdapter;
import org.apollo.data.gateway.infrastructure.framework.web.ServletServerHttpResponseAdapter;
import org.apollo.gateway.common.constant.AppConstant;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:27:20
 */
@Slf4j
@RestController
@RequestMapping("/openapi")
@Tag(name = "对外提供统一接口")
@RequiredArgsConstructor
public class DataController {

    private final RequestAPIService requestAPIService;


    /**
     * 统一数据交换入口（V1-V4 多 path 兼容）。
     *
     * <p>路径与版本对应：/pushData（V1）、/V2/pushData（V2）、/V3/pushData（V3，兼容别名）、
     * /V4/exchangeData（V4，推荐新集成使用）。四个路径共用同一实现，签名材料只存在于 Header，
     * body 仅保留 code 与 param；03 号验签过滤器仅对 V3/V4 路径生效。</p>
     *
     * @param appId 应用ID
     * @param dataRequest 仅包含接口编码与请求参数的 DTO
     * @param request Servlet请求，用于桥接原始 body bytes
     * @param response Servlet响应
     * @return Mono 包装的处理结果
     */
    @PostMapping({"/V4/exchangeData", "/V3/pushData", "/V2/pushData", "/pushData"})
    @Operation(summary = "第三方数据交换到数据网关")
    @HttpRequestLog(value = "第三方数据交换到数据网关")
    public Mono<R> exchangeData(@RequestHeader(value = AppConstant.APP_ID) String appId,
                                @Valid @RequestBody OpenApiDataRequest dataRequest,
                                HttpServletRequest request,
                                HttpServletResponse response) {
        return Mono.defer(() -> {
            RequestLocalContextHolder.setUserId(0L);
            RequestLocalContextHolder.setName("openapi");
            return requestAPIService.transformRequest(
                    appId,
                    dataRequest,
                    new ServletServerHttpRequestAdapter(request),
                    new ServletServerHttpResponseAdapter(response));
        });
    }


}
