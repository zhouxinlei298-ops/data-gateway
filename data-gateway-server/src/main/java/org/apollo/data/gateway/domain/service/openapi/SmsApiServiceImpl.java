package org.apollo.data.gateway.domain.service.openapi;

import cn.hutool.core.text.StrFormatter;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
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
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.openapi.SmsApiService;
import org.apollo.data.gateway.domain.model.dto.system.SmsSendBatchDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsSendDTO;
import org.apollo.data.gateway.domain.repository.system.SmsRecordRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate;
import org.apollo.data.gateway.infrastructure.framework.sms.TenantSmsClientProvider;
import org.apollo.data.gateway.infrastructure.framework.sms.TenantSmsService;
import org.apollo.gateway.common.constant.MessageCacheConstants;
import org.apollo.gateway.common.constant.SmsParamConstant;
import org.apollo.gateway.common.enums.SmsTemplateEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 短信发送 服务实现类
 *
 * @author zhouxinlei
 * @since 2023-11-30 10:48:00
 * @see SmsApiService
 */
@Slf4j
@Service
public class SmsApiServiceImpl implements SmsApiService {

    private static final Duration SMS_SEND_RATE_LIMIT_DURATION = Duration.ofMinutes(1L);

    private static final String SMS_SEND_RATE_LIMIT_VALUE = "1";

    @Autowired
    private CacheService cacheService;

    @Autowired
    private SmsRecordRepository smsRecordRepository;

    @Autowired
    private TenantSmsClientProvider tenantSmsClientProvider;

    private TenantSmsService resolveSmsService(String tenantId) {
        String contextTenantId = "master";
        if (StringUtils.isNotEmpty(tenantId)){
            contextTenantId = RequestLocalContextHolder.getTenantId();
            ArgumentAssert.isFalse(
                    StrUtil.isNotBlank(contextTenantId) && !StrUtil.equals(contextTenantId, tenantId),
                    "请求租户与当前租户不匹配");
        }else {
            RequestLocalContextHolder.setTenantId(contextTenantId);
        }
        ArgumentAssert.notEmpty(contextTenantId, "租户ID不能为空");
        return tenantSmsClientProvider.get(contextTenantId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String sendVerificationCode(String tenantId, String mobile, SmsTemplateEnum smsType) {
        ArgumentAssert.notNull(smsType, "验证码类型不为空");
        String normalizedMobile = normalizePhone(mobile);
        TenantSmsService tenantSmsService = resolveSmsService(tenantId);
        SmsProperties tenantSmsProperties = tenantSmsService.getProperties();
        ISmsService tenantSmsSender = tenantSmsService.getService();
        SmsTemplate smsTemplate = tenantSmsService.getTemplate(smsType);
        String smsTenantId = tenantSmsService.getTenantId();
        Set<String> phones = reserveSendQuota(smsTenantId, Set.of(normalizedMobile));
        SendSmsReq sendSmsReq = new SendSmsReq();
        sendSmsReq.setPhones(phones);
        String cacheKey = StrFormatter.format("{}:{}:{}:{}", smsTenantId, MessageCacheConstants.SMS_CACHE_PREFIX_KEY,
                normalizedMobile, smsType.name());
        String smsCode = RandomUtil.randomNumbers(6);
        TreeMap<String, Object> templateParams = Maps.newTreeMap();
        templateParams.put(SmsParamConstant.CODE, smsCode);
        sendSmsReq.setTemplateParams(templateParams);
        sendSmsReq.setTemplateId(smsTemplate.getProviderTemplateId());
        sendSmsReq.setSign(tenantSmsProperties.getSign());
        String templateContent = smsTemplate.getContentTemplate();
        sendSmsReq.setTemplateContent(templateContent);
        sendSmsReq.setDesc(smsTemplate.getTemplateName());
        SmsResult smsResult = tenantSmsSender.sendSms(sendSmsReq);
        SmsRecord smsRecord = new SmsRecord();
        smsRecord.setTitle(smsTemplate.getTemplateName());
        smsRecord.setType(smsType.name().toLowerCase(Locale.ROOT));
        smsRecord.setTypeName(smsTemplate.getTemplateName());
        smsRecord.setTemplateParam(JsonUtils.getJson().toJson(templateParams));
        String format = StrFormatter.format(templateContent, smsCode);
        smsRecord.setContext(format);
        smsRecord.setReceiver(normalizedMobile);
        if (smsResult.getIsSuccess()) {
            cacheService.set(cacheKey, smsCode, Duration.ofMinutes(1L));
            log.info("手机号为【{}】的{}短信验证码为：{}", normalizedMobile, smsType.name(), smsCode);
            smsRecord.setStatus(1);
        } else {
            smsRecord.setStatus(-1);
        }
        smsRecord.setSmsResult(smsResult.getResponse());
        smsRecord.setCreateTime(LocalDateTime.now());
        smsRecordRepository.save(smsRecord);
        return smsCode;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SmsRecord sendMessage(String tenantId, SmsSendDTO smsSendDto) {
        try {
            ArgumentAssert.notNull(smsSendDto, "短信发送对象不为空");
            Set<String> phones = smsSendDto.getPhones();
            ArgumentAssert.notEmpty(phones, "手机号不为空");
            SmsTemplateEnum smsTemplateEnum = SmsTemplateEnum.getByName(smsSendDto.getSmsTemplate());
            ArgumentAssert.notNull(smsTemplateEnum, "短信模板不为空");
            TenantSmsService tenantSmsService = resolveSmsService(tenantId);
            SmsTemplate smsTemplate = tenantSmsService.getTemplate(smsTemplateEnum);
            SmsProperties tenantSmsProperties = tenantSmsService.getProperties();
            ISmsService tenantSmsSender = tenantSmsService.getService();
            String smsTenantId = tenantSmsService.getTenantId();
            String sign = tenantSmsProperties.getSign();
            ArgumentAssert.notEmpty(sign, "短信签名不能为空");

            Set<String> validPhones = reserveSendQuota(smsTenantId, phones);
            SendSmsReq sendSmsReq = new SendSmsReq();
            sendSmsReq.setPhones(validPhones);
            TreeMap<String, Object> templateParamMap = smsSendDto.getTemplateParams();
            sendSmsReq.setTemplateParams(templateParamMap);
            sendSmsReq.setTemplateId(smsTemplate.getProviderTemplateId());
            sendSmsReq.setSign(sign);

            String templateContent = smsTemplate.getContentTemplate();
            sendSmsReq.setTemplateContent(templateContent);
            sendSmsReq.setDesc(smsTemplate.getTemplateName());

            SmsResult smsResult = tenantSmsSender.sendSms(sendSmsReq);

            SmsRecord smsRecord = new SmsRecord();
            smsRecord.setRequestId(smsSendDto.getRequestId());
            smsRecord.setTitle(smsTemplate.getTemplateName());
            smsRecord.setType(smsTemplateEnum.name().toLowerCase(Locale.ROOT));
            smsRecord.setTypeName(smsTemplate.getTemplateName());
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
            smsRecord.setCreateTime(LocalDateTime.now());
            smsRecordRepository.save(smsRecord);
            return smsRecord;
        } catch (IllegalArgumentException e) {
            log.error("参数校验失败: {}", e.getMessage());
            throw e;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<SmsRecord> sendBatchMessage(String tenantId, SmsSendBatchDTO smsSendBatchDto) {
        List<SmsSendDTO> smsSendList = smsSendBatchDto.getSmsSendList();
        List<SmsRecord> smsRecords = Lists.newArrayList();
        for (SmsSendDTO smsSendDto : smsSendList) {
            SmsRecord smsRecord = sendMessage(tenantId, smsSendDto);
            if (ObjectUtils.isNotEmpty(smsRecord)) {
                smsRecords.add(smsRecord);
            }
        }
        return smsRecords;
    }

    private String normalizePhone(String phone) {
        String normalizedPhone = StrUtil.trim(phone);
        ArgumentAssert.notEmpty(normalizedPhone, "手机号不能为空");
        return normalizedPhone;
    }

    private Set<String> reserveSendQuota(String tenantId, Set<String> phones) {
        ArgumentAssert.notEmpty(phones, "手机号不为空");
        Set<String> normalizedPhones = phones.stream()
                .map(this::normalizePhone)
                .collect(Collectors.toCollection(Sets::newLinkedHashSet));
        ArgumentAssert.notEmpty(normalizedPhones, "手机号不为空");

        List<String> reservedKeys = Lists.newArrayList();
        try {
            for (String phone : normalizedPhones) {
                String rateLimitKey = StrFormatter.format("{}:{}:{}", tenantId,
                        MessageCacheConstants.SMS_SEND_RATE_LIMIT_PREFIX_KEY, phone);
                boolean reserved = cacheService.setIfAbsent(
                        rateLimitKey, SMS_SEND_RATE_LIMIT_VALUE, SMS_SEND_RATE_LIMIT_DURATION);
                if (!reserved) {
                    throw new IllegalArgumentException("短信已发送，1分钟内同一手机号只能发送一次，请稍后再试。");
                }
                reservedKeys.add(rateLimitKey);
            }
        } catch (RuntimeException exception) {
            releaseReservedQuota(reservedKeys);
            throw exception;
        }
        return normalizedPhones;
    }

    private void releaseReservedQuota(List<String> reservedKeys) {
        if (reservedKeys.isEmpty()) {
            return;
        }
        try {
            cacheService.del(reservedKeys.toArray(String[]::new));
        } catch (RuntimeException exception) {
            log.warn("短信发送频控占位回退失败", exception);
        }
    }

}
