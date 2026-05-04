package org.apollo.data.gateway.interfaces.controller.openapi;


import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.openapi.SmsApiService;
import org.apollo.data.gateway.domain.model.dto.system.SmsSendBatchDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsSendDTO;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.apollo.gateway.common.enums.SmsTemplateEnum;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * description: 短信发送管理
 *
 * @author zhouxinlei
 * @since 2022-11-09 14:18:04
 */
@Slf4j
//@ResponseResultResult
@RestController
@RequestMapping("/sms")
@Valid
@Tag(name = "短信API管理")
public class SmsController {

    @Resource
    private SmsApiService smsApiService;

    @Operation(summary = "发送验证码")
    @HttpRequestLog(value = "发送验证码")
    @GetMapping("/sendVerificationCode")
    public R<String> sendVerificationCode(@RequestParam String mobile,
                                          @RequestParam SmsTemplateEnum smsType) {
        return R.success(smsApiService.sendVerificationCode(mobile, smsType));
    }

    @Operation(summary = "发送短信")
    @HttpRequestLog(value = "发送短信")
    @PostMapping("/sendMessage")
    public R<SmsRecord> sendMessage(@RequestBody SmsSendDTO smsTemplateDTO) {
        return R.success(smsApiService.sendMessage(smsTemplateDTO));
    }

    @Operation(summary = "批量发送短信")
    @HttpRequestLog(value = "批量发送短信")
    @PostMapping("/sendBatchMessage")
    public R<List<SmsRecord>> sendBatchMessage(@Validated @RequestBody SmsSendBatchDTO smsSendBatchDto) {
        return R.success(smsApiService.sendBatchMessage(smsSendBatchDto));
    }

}
