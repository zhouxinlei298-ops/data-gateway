package org.apollo.data.gateway.domain.service.openapi;

import cn.hutool.core.text.StrFormatter;
import cn.hutool.core.util.RandomUtil;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.sms.autoconfigure.SmsProperties;
import com.github.sparkzxl.sms.entity.SmsResult;
import com.github.sparkzxl.sms.request.SendSmsReq;
import com.github.sparkzxl.sms.service.ISmsService;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.application.service.openapi.SmsApiService;
import org.apollo.data.gateway.domain.model.dto.system.SmsSendBatchDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsSendDTO;
import org.apollo.data.gateway.domain.repository.system.SmsRecordRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.apollo.gateway.common.constant.MessageCacheConstants;
import org.apollo.gateway.common.constant.SmsParamConstant;
import org.apollo.gateway.common.enums.SmsTemplateEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * description: 短信发送 服务实现类
 *
 * @author zhouxinlei
 * @since 2023-11-30 10:48:00
 */
@Slf4j
@Service
public class SmsApiServiceImpl implements SmsApiService {

    @Autowired
    private CacheService cacheService;
    @Autowired(required = false)
    private ISmsService smsService;
    @Autowired
    private SmsRecordRepository smsRecordRepository;
    @Autowired(required = false)
    private SmsProperties smsProperties;

    @Override
    public String sendVerificationCode(String mobile, SmsTemplateEnum smsType) {
        ArgumentAssert.notNull(smsType, "验证码类型不为空");
        SendSmsReq sendSmsReq = new SendSmsReq();
        sendSmsReq.setPhones(Sets.newHashSet(mobile));
        String tenantId = RequestLocalContextHolder.getTenantId();
        String cacheKey = StrFormatter.format("{}:{}:{}:{}", tenantId, MessageCacheConstants.SMS_CACHE_PREFIX_KEY, mobile, smsType.name());
        boolean isExists = cacheService.exists(cacheKey);
        ArgumentAssert.isFalse(isExists, "验证码已发送，有效期1分钟，请耐心等待，勿重复点击。");
        String smsCode = RandomUtil.randomNumbers(6);
        TreeMap<String, Object> templateParams = Maps.newTreeMap();
        templateParams.put(SmsParamConstant.CODE, smsCode);
        sendSmsReq.setTemplateParams(templateParams);
        sendSmsReq.setTemplateId(smsType.getId());
        sendSmsReq.setSign(smsProperties.getSign());
        String templateContent = StrFormatter.format(smsType.getTemplate(), smsProperties.getSign());
        sendSmsReq.setTemplateContent(templateContent);
        SmsResult smsResult = smsService.sendSms(sendSmsReq);
        SmsRecord smsRecord = new SmsRecord();
        smsRecord.setTitle(smsType.getDesc());
        smsRecord.setType(smsType.getId());
        smsRecord.setTypeName(smsType.getDesc());
        smsRecord.setTemplateParam(JsonUtils.getJson().toJson(templateParams));
        String format = StrFormatter.format(smsType.getTemplate(), smsProperties.getSign(), smsCode);
        smsRecord.setContext(format);
        smsRecord.setReceiver(mobile);
        if (smsResult.getIsSuccess()) {
            cacheService.set(cacheKey, smsCode, Duration.ofMinutes(1L));
            log.info("手机号为【{}】的{}短信验证码为：{}", mobile, smsType.name(), smsCode);
            smsRecord.setStatus(1);
        } else {
            smsRecord.setStatus(-1);
        }
        smsRecord.setSmsResult(smsResult.getResponse());
        smsRecordRepository.save(smsRecord);
        return smsCode;
    }

    @Override
    public SmsRecord sendMessage(SmsSendDTO smsSendDto) {
        try {
            ArgumentAssert.notNull(smsSendDto, "短信发送对象不为空");
            Set<String> phones = smsSendDto.getPhones();
            ArgumentAssert.notEmpty(phones, "手机号不为空");
            SmsTemplateEnum smsTemplateEnum = SmsTemplateEnum.getByName(smsSendDto.getSmsTemplate());
            ArgumentAssert.notNull(smsTemplateEnum, "短信模板不为空");

            // 过滤无效电话号码
            Set<String> validPhones = phones.stream()
                    .filter(phone -> phone != null && !phone.trim().isEmpty())
                    .collect(Collectors.toSet());

            SendSmsReq sendSmsReq = new SendSmsReq();
            sendSmsReq.setPhones(validPhones);
            TreeMap<String, Object> templateParamMap = smsSendDto.getTemplateParams();
            sendSmsReq.setTemplateParams(templateParamMap);
            sendSmsReq.setTemplateId(smsTemplateEnum.getId());
            String sign = smsProperties.getSign();
            ArgumentAssert.notEmpty(sign, "短信签名不能为空");
            sendSmsReq.setSign(sign);

            // 验证和转义输入
            String templateContent = StrFormatter.format(smsTemplateEnum.getTemplate(), sign);
            sendSmsReq.setTemplateContent(templateContent);

            SmsResult smsResult = smsService.sendSms(sendSmsReq);

            SmsRecord smsRecord = new SmsRecord();
            smsRecord.setRequestId(smsSendDto.getRequestId());
            smsRecord.setTitle(smsTemplateEnum.getDesc());
            smsRecord.setType(smsTemplateEnum.name().toLowerCase(Locale.ROOT));
            smsRecord.setTypeName(smsTemplateEnum.getDesc());
            smsRecord.setTemplateParam(JsonUtils.getJson().toJson(templateParamMap));

            // 格式化上下文并记录日志
            String context = StrFormatter.format(templateContent, templateParamMap, false);
            smsRecord.setContext(context);
            smsRecord.setReceiver(String.join(",", validPhones));

            if (smsResult.getIsSuccess()) {
                smsRecord.setStatus(1);
            } else {
                smsRecord.setStatus(-1);
                log.error("发送短信失败: {}", smsResult.getResponse());
            }

            smsRecord.setSmsResult(smsResult.getResponse());
            smsRecordRepository.save(smsRecord);
            return smsRecord;
        } catch (IllegalArgumentException e) {
            log.error("参数校验失败: {}", e.getMessage());
            throw e;
        }
    }

    @Override
    public List<SmsRecord> sendBatchMessage(SmsSendBatchDTO smsSendBatchDto) {
        List<SmsSendDTO> smsSendList = smsSendBatchDto.getSmsSendList();
        List<SmsRecord> smsRecords = Lists.newArrayList();
        for (SmsSendDTO smsSendDto : smsSendList) {
            SmsRecord smsRecord = sendMessage(smsSendDto);
            if (ObjectUtils.isNotEmpty(smsRecord)) {
                smsRecords.add(smsRecord);
            }
        }
        return smsRecords;
    }
}
