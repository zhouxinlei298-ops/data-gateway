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
 * 短信发送管理
 *
 * @author zhouxinlei
 * @since 2022-11-09 14:18:04
 * @see org.apollo.data.gateway.application.service.openapi.SmsApiService
 */
@Slf4j
// @ResponseResultResult
@RestController
@RequestMapping("/sms")
@Valid
@Tag(name = "短信API管理")
public class SmsController {

    @Resource
    private SmsApiService smsApiService;

    /**
     * 按应用所属租户发送指定用途的短信验证码。
     *
     * @param appId 业务应用标识
     * @param mobile 接收手机号
     * @param smsType 业务短信模板枚举
     * @return 短信发送结果
     */
    @Operation(summary = "发送验证码")
    @HttpRequestLog(value = "发送验证码")
    @GetMapping("/sendVerificationCode")
    public R<String> sendVerificationCode(@RequestHeader("appId") String appId,
                                          @RequestParam String mobile,
                                          @RequestParam SmsTemplateEnum smsType) {
        return R.success(smsApiService.sendVerificationCode(appId, mobile, smsType));
    }

    /**
     * 按应用所属租户发送单条短信。
     *
     * @param appId 业务应用标识
     * @param smsTemplateDTO 短信模板条件或变更数据
     * @return 短信发送结果
     */
    @Operation(summary = "发送短信")
    @HttpRequestLog(value = "发送短信")
    @PostMapping("/sendMessage")
    public R<SmsRecord> sendMessage(@RequestHeader("appId") String appId,
                                    @RequestBody SmsSendDTO smsTemplateDTO) {
        return R.success(smsApiService.sendMessage(appId, smsTemplateDTO));
    }

    /**
     * 按应用所属租户批量发送短信。
     *
     * @param appId 业务应用标识
     * @param smsSendBatchDto 批量短信发送请求
     * @return 短信发送结果
     */
    @Operation(summary = "批量发送短信")
    @HttpRequestLog(value = "批量发送短信")
    @PostMapping("/sendBatchMessage")
    public R<List<SmsRecord>> sendBatchMessage(@RequestHeader("appId") String appId,
                                               @Validated @RequestBody SmsSendBatchDTO smsSendBatchDto) {
        return R.success(smsApiService.sendBatchMessage(appId, smsSendBatchDto));
    }

}
