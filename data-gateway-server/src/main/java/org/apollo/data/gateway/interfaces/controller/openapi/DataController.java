package org.apollo.data.gateway.interfaces.controller.openapi;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.openapi.RequestAPIService;
import org.apollo.gateway.common.constant.AppConstant;
import org.apollo.data.gateway.domain.model.dto.openapi.OpenApiDataSignRequest;
import org.phoenix.core.base.result.R;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.log.annotation.HttpRequestLog;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:27:20
 */
@Slf4j
@RestController
@RequestMapping("/openapi")
@Api(tags = {"对外提供统一接口"})
@RequiredArgsConstructor
public class DataController {

    private final RequestAPIService requestAPIService;


    @PostMapping("/pushData")
    @ApiOperation(value = "第三方推送数据到数据网关")
    @HttpRequestLog(value = "保第三方推送数据到数据网关")
    public R pushData(@RequestHeader(value = AppConstant.APP_ID) String appId,
                      @Valid @RequestBody OpenApiDataSignRequest dataRequest,
                      HttpServletRequest request,
                      HttpServletResponse response) {
        RequestLocalContextHolder.setUserId(0L);
        RequestLocalContextHolder.setName("openapi");
        return requestAPIService.transformRequest(appId, dataRequest, request, response);
    }


    @PostMapping("/V2/pushData")
    @ApiOperation(value = "第三方推送数据到数据网关V2")
    @HttpRequestLog(value = "第三方推送数据到数据网关V2")
    public R pushDataV2(@RequestHeader(value = AppConstant.APP_ID) String appId,
                        @Valid @RequestBody OpenApiDataSignRequest signRequest,
                        HttpServletRequest request,
                        HttpServletResponse response) {
        RequestLocalContextHolder.setUserId(0L);
        RequestLocalContextHolder.setName("openapi");
        return requestAPIService.transformRequest(appId, signRequest, request, response);
    }


}
