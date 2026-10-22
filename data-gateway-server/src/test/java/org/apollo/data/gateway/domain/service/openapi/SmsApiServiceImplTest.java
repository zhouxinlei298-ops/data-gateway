package org.apollo.data.gateway.domain.service.openapi;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeMap;

import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.sms.autoconfigure.SmsProperties;
import com.github.sparkzxl.sms.entity.SmsResult;
import com.github.sparkzxl.sms.request.SendSmsReq;
import com.github.sparkzxl.sms.service.ISmsService;
import org.apollo.data.gateway.domain.model.dto.system.SmsSendDTO;
import org.apollo.data.gateway.domain.repository.system.SmsRecordRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate;
import org.apollo.data.gateway.infrastructure.framework.sms.TenantSmsClientProvider;
import org.apollo.data.gateway.infrastructure.framework.sms.TenantSmsService;
import org.apollo.gateway.common.enums.SmsTemplateEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 短信发送落库与验证码防重契约测试。
 *
 * @author zhouxinlei
 * @since 2026-10-22
 */
@ExtendWith(MockitoExtension.class)
class SmsApiServiceImplTest {

    private static final String TENANT_ID = "tenant-a";

    @Mock
    private CacheService cacheService;

    @Mock
    private SmsRecordRepository smsRecordRepository;

    @Mock
    private TenantSmsClientProvider tenantSmsClientProvider;

    @Mock
    private TenantSmsService tenantSmsService;

    @Mock
    private ISmsService smsSender;

    @InjectMocks
    private SmsApiServiceImpl smsApiService;

    /**
     * 通用消息发送成功后，必须按厂商响应生成发送记录并写入创建时间。
     */
    @Test
    void sendMessagePersistsSuccessRecordWithCreateTime() {
        mockTenantRuntime();
        SmsProperties properties = new SmsProperties();
        properties.setSign("测试签名");
        when(tenantSmsService.getProperties()).thenReturn(properties);
        SmsResult result = SmsResult.builder().isSuccess(true).response("provider-ok").build();
        when(smsSender.sendSms(any(SendSmsReq.class))).thenReturn(result);
        when(smsRecordRepository.save(any(SmsRecord.class))).thenReturn(true);

        SmsSendDTO request = new SmsSendDTO();
        request.setRequestId("request-1");
        request.setSmsTemplate(SmsTemplateEnum.REGISTER.name());
        request.setPhones(new LinkedHashSet<>(Set.of("13800138000", " ")));
        TreeMap<String, Object> params = new TreeMap<>();
        params.put("code", "9527");
        request.setTemplateParams(params);

        SmsRecord response = smsApiService.sendMessage(TENANT_ID, request);

        ArgumentCaptor<SendSmsReq> requestCaptor = ArgumentCaptor.forClass(SendSmsReq.class);
        verify(smsSender).sendSms(requestCaptor.capture());
        assertThat(requestCaptor.getValue().getPhones()).containsExactly("13800138000");
        assertThat(requestCaptor.getValue().getTemplateId()).isEqualTo("PROVIDER_REGISTER");
        assertThat(requestCaptor.getValue().getSign()).isEqualTo("测试签名");
        assertThat(requestCaptor.getValue().getTemplateParams()).containsEntry("code", "9527");

        ArgumentCaptor<SmsRecord> recordCaptor = ArgumentCaptor.forClass(SmsRecord.class);
        verify(smsRecordRepository).save(recordCaptor.capture());
        assertThat(response.getStatus()).isEqualTo(1);
        assertThat(response.getRequestId()).isEqualTo("request-1");
        assertThat(response.getReceiver()).isEqualTo("13800138000");
        assertThat(response.getType()).isEqualTo("register");
        assertThat(response.getSmsResult()).isEqualTo("provider-ok");
        assertThat(response.getCreateTime()).isNotNull().isBeforeOrEqualTo(LocalDateTime.now());
        assertThat(recordCaptor.getValue().getCreateTime()).isNotNull();
    }

    /**
     * 验证码发送成功后才写入一分钟防重缓存，发送记录同样必须有创建时间。
     */
    @Test
    void sendVerificationCodeCachesCodeAfterProviderSuccess() {
        mockTenantRuntime();
        SmsProperties properties = new SmsProperties();
        properties.setSign("测试签名");
        when(tenantSmsService.getProperties()).thenReturn(properties);
        when(tenantSmsService.getTenantId()).thenReturn(TENANT_ID);
        when(cacheService.exists(anyString())).thenReturn(false);
        SmsResult result = SmsResult.builder().isSuccess(true).response("provider-ok").build();
        when(smsSender.sendSms(any(SendSmsReq.class))).thenReturn(result);

        String code = smsApiService.sendVerificationCode(TENANT_ID, "13800138000", SmsTemplateEnum.REGISTER);

        assertThat(code).matches("\\d{6}");

        ArgumentCaptor<SendSmsReq> requestCaptor = ArgumentCaptor.forClass(SendSmsReq.class);
        verify(smsSender).sendSms(requestCaptor.capture());
        assertThat(requestCaptor.getValue().getTemplateParams()).containsEntry("code", code);

        ArgumentCaptor<String> cacheKeyCaptor = ArgumentCaptor.forClass(String.class);
        verify(cacheService).set(cacheKeyCaptor.capture(), eq(code), eq(Duration.ofMinutes(1L)));
        assertThat(cacheKeyCaptor.getValue()).contains(TENANT_ID, "13800138000", SmsTemplateEnum.REGISTER.name());

        ArgumentCaptor<SmsRecord> recordCaptor = ArgumentCaptor.forClass(SmsRecord.class);
        verify(smsRecordRepository).save(recordCaptor.capture());
        assertThat(recordCaptor.getValue().getStatus()).isEqualTo(1);
        assertThat(recordCaptor.getValue().getReceiver()).isEqualTo("13800138000");
        assertThat(recordCaptor.getValue().getCreateTime()).isNotNull();
    }

    /**
     * 厂商返回失败时，发送失败结果仍必须落库用于管理端排查。
     */
    @Test
    void sendMessagePersistsProviderFailure() {
        mockTenantRuntime();
        SmsProperties properties = new SmsProperties();
        properties.setSign("测试签名");
        when(tenantSmsService.getProperties()).thenReturn(properties);
        SmsResult result = SmsResult.builder().isSuccess(false).response("provider-failed").build();
        when(smsSender.sendSms(any(SendSmsReq.class))).thenReturn(result);

        SmsSendDTO request = new SmsSendDTO();
        request.setSmsTemplate(SmsTemplateEnum.REGISTER.name());
        request.setPhones(Set.of("13800138000"));

        SmsRecord response = smsApiService.sendMessage(TENANT_ID, request);

        assertThat(response.getStatus()).isEqualTo(-1);
        assertThat(response.getSmsResult()).isEqualTo("provider-failed");

        ArgumentCaptor<SmsRecord> recordCaptor = ArgumentCaptor.forClass(SmsRecord.class);
        verify(smsRecordRepository).save(recordCaptor.capture());
        assertThat(recordCaptor.getValue().getStatus()).isEqualTo(-1);
        assertThat(recordCaptor.getValue().getCreateTime()).isNotNull();
    }

    private void mockTenantRuntime() {
        SmsTemplate template = new SmsTemplate()
                .setTemplateName("注册验证码")
                .setProviderTemplateId("PROVIDER_REGISTER")
                .setContentTemplate("【测试】验证码：{}");
        when(tenantSmsClientProvider.get(TENANT_ID)).thenReturn(tenantSmsService);
        when(tenantSmsService.getService()).thenReturn(smsSender);
        when(tenantSmsService.getTemplate(SmsTemplateEnum.REGISTER)).thenReturn(template);
    }

}
