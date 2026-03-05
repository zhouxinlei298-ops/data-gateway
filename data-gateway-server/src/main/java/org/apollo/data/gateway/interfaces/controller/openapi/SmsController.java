package org.apollo.data.gateway.interfaces.controller.openapi;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.openapi.SmsApiService;
import org.apollo.data.gateway.domain.model.dto.system.SmsSendBatchDTO;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.apollo.gateway.common.enums.SmsTemplateEnum;
import org.apollo.data.gateway.domain.model.dto.system.SmsSendDTO;
import org.phoenix.core.base.result.R;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * description: 短信发送管理
 *
 * @author zhouxinlei
 * @since 2022-11-09 14:18:04
 */
@Slf4j
//@ResponseResult
@RestController
@RequestMapping("/sms")
@Valid
@Api(tags = {"短信API管理"})
public class SmsController {

    @Resource
    private SmsApiService smsApiService;

    @ApiOperation(value = "发送验证码")
    @GetMapping("/sendVerificationCode")
    public R<String> sendVerificationCode(@RequestParam String mobile,
                                          @RequestParam SmsTemplateEnum smsType) {
        return R.success(smsApiService.sendVerificationCode(mobile, smsType));
    }

    @ApiOperation(value = "发送短信", response = SmsRecord.class)
    @PostMapping("/sendMessage")
    public R<SmsRecord> sendMessage(@RequestBody SmsSendDTO smsTemplateDTO) {
        return R.success(smsApiService.sendMessage(smsTemplateDTO));
    }

    @ApiOperation(value = "批量发送短信", response = SmsRecord.class)
    @PostMapping("/sendBatchMessage")
    public R<List<SmsRecord>> sendBatchMessage(@Validated @RequestBody SmsSendBatchDTO smsSendBatchDto) {
        return R.success(smsApiService.sendBatchMessage(smsSendBatchDto));
    }

}
