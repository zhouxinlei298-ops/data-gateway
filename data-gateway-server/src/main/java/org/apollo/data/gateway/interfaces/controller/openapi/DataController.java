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
import org.apollo.data.gateway.domain.model.dto.openapi.OpenApiDataSignRequest;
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


    @PostMapping("/pushData")
    @Operation(summary = "第三方推送数据到数据网关")
    @HttpRequestLog(value = "第三方推送数据到数据网关")
    public Mono<R> pushData(@RequestHeader(value = AppConstant.APP_ID) String appId,
                            @Valid @RequestBody OpenApiDataSignRequest dataRequest,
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


    @PostMapping("/V2/pushData")
    @Operation(summary = "第三方推送数据到数据网关V2")
    @HttpRequestLog(value = "第三方推送数据到数据网关V2")
    public Mono<R> pushDataV2(@RequestHeader(value = AppConstant.APP_ID) String appId,
                              @Valid @RequestBody OpenApiDataSignRequest signRequest,
                              HttpServletRequest request,
                              HttpServletResponse response) {
        return Mono.defer(() -> {
            RequestLocalContextHolder.setUserId(0L);
            RequestLocalContextHolder.setName("openapi");
            return requestAPIService.transformRequest(
                    appId,
                    signRequest,
                    new ServletServerHttpRequestAdapter(request),
                    new ServletServerHttpResponseAdapter(response));
        });
    }


}
