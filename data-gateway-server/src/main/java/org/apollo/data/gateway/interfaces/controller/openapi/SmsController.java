package org.apollo.data.gateway.interfaces.controller.openapi;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.domain.constant.enums.SmsVerificationCodeTypeEnum;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateDTO;
import org.apollo.open.docking.application.service.openapi.ISmsApiService;
import org.phoenix.core.base.result.R;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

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
    private ISmsApiService smsApiService;

    @ApiOperation(value = "发送验证码")
    @GetMapping("/sendVerificationCode")
    public R<String> sendVerificationCode(@RequestParam String mobile,
                                          @RequestParam SmsVerificationCodeTypeEnum smsType) {
        return R.success(smsApiService.sendVerificationCode(mobile, smsType));
    }

    @ApiOperation(value = "发送短信")
    @PostMapping("/sendMessage")
    public R<Boolean> sendMessage(@RequestBody SmsTemplateDTO smsTemplateDTO) {
        return R.success(smsApiService.sendMessage(smsTemplateDTO));
    }

}
