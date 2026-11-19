package org.apollo.data.gateway.domain.service.openapi;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeMap;

import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.sms.autoconfigure.SmsProperties;
import com.github.sparkzxl.sms.entity.SmsResult;
import com.github.sparkzxl.sms.request.SendSmsReq;
import com.github.sparkzxl.sms.service.ISmsService;
import org.apollo.data.gateway.domain.model.dto.system.SmsSendDTO;
import org.apollo.data.gateway.domain.repository.system.SmsRecordRepository;
import org.apollo.data.gateway.domain.repository.system.SmsTemplateRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate;
import org.apollo.data.gateway.infrastructure.framework.sms.TenantSmsClientProvider;
import org.apollo.data.gateway.infrastructure.framework.sms.TenantSmsService;
import org.apollo.gateway.common.enums.SmsTemplateEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatRuntimeException;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verifyNoInteractions;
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
    private static final String RATE_LIMIT_KEY = "tenant-a:sms:send-rate-limit:13800138000";
    private static final Duration RATE_LIMIT_TTL = Duration.ofMinutes(1L);

    @Mock
    private CacheService cacheService;

    @Mock
    private SmsRecordRepository smsRecordRepository;

    @Mock
    private TenantSmsClientProvider tenantSmsClientProvider;

    @Mock
    private SmsTemplateRepository smsTemplateRepository;

    @Mock
    private ISmsService smsSender;

    /**
     * TenantSmsService 是 final 值对象，测试构造真实实例而不做 mock。
     */
    private TenantSmsService tenantSmsService;

    @InjectMocks
    private SmsApiServiceImpl smsApiService;

    /**
     * resolveSmsService 会写入请求上下文租户，用例结束后必须清理，避免用例间污染。
     */
    @org.junit.jupiter.api.AfterEach
    void clearRequestContext() {
        RequestLocalContextHolder.remove();
    }

    /**
     * 通用消息发送成功前必须原子占位频控，随后按厂商响应生成发送记录并写入创建时间。
     */
    @Test
    void sendMessagePersistsSuccessRecordWithCreateTime() {
        mockTenantRuntime();
        mockAvailableQuota();
        SmsResult result = SmsResult.builder().isSuccess(true).response("provider-ok").build();
        when(smsSender.sendSms(any(SendSmsReq.class))).thenReturn(result);
        when(smsRecordRepository.save(any(SmsRecord.class))).thenReturn(true);

        SmsSendDTO request = new SmsSendDTO();
        request.setRequestId("request-1");
        request.setSmsTemplate(SmsTemplateEnum.REGISTER.name());
        request.setPhones(phones("13800138000"));
        TreeMap<String, Object> params = new TreeMap<>();
        params.put("code", "9527");
        request.setTemplateParams(params);

        SmsRecord response = smsApiService.sendMessage(TENANT_ID, request);

        ArgumentCaptor<String> rateKeyCaptor = ArgumentCaptor.forClass(String.class);
        verify(cacheService).setIfAbsent(rateKeyCaptor.capture(), eq("1"), eq(RATE_LIMIT_TTL));
        assertThat(rateKeyCaptor.getValue()).isEqualTo(RATE_LIMIT_KEY);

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
     * 验证码必须发送前占位一分钟频控，且频控键不携带短信模板类型。
     */
    @Test
    void sendVerificationCodeReservesPhoneQuotaBeforeProvider() {
        mockTenantRuntime();
        mockAvailableQuota();
        SmsResult result = SmsResult.builder().isSuccess(true).response("provider-ok").build();
        when(smsSender.sendSms(any(SendSmsReq.class))).thenReturn(result);

        String code = smsApiService.sendVerificationCode(TENANT_ID, "13800138000", SmsTemplateEnum.REGISTER);

        assertThat(code).matches("\\d{6}");

        InOrder sendOrder = inOrder(cacheService, smsSender);
        sendOrder.verify(cacheService).setIfAbsent(RATE_LIMIT_KEY, "1", RATE_LIMIT_TTL);
        sendOrder.verify(smsSender).sendSms(any(SendSmsReq.class));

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
     * 同一手机号在一分钟内换用另一个短信模板，仍然必须被同一个频控键拒绝。
     */
    @Test
    void sendVerificationCodeRejectsSamePhoneAcrossTemplateTypes() {
        mockTenantRuntime();
        when(cacheService.setIfAbsent(RATE_LIMIT_KEY, "1", RATE_LIMIT_TTL)).thenReturn(false);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> smsApiService.sendVerificationCode(
                        TENANT_ID, "13800138000", SmsTemplateEnum.FORGOT_PASSWORD))
                .withMessage("短信已发送，1分钟内同一手机号只能发送一次，请稍后再试。");

        verifyNoInteractions(smsSender, smsRecordRepository);
    }

    /**
     * 验证码厂商失败也必须保留一分钟占位，失败结果仍落库用于管理端排查。
     */
    @Test
    void sendVerificationCodeProviderFailureKeepsQuotaAndPersistsRecord() {
        mockTenantRuntime();
        mockAvailableQuota();
        SmsResult result = SmsResult.builder().isSuccess(false).response("provider-failed").build();
        when(smsSender.sendSms(any(SendSmsReq.class))).thenReturn(result);

        String code = smsApiService.sendVerificationCode(TENANT_ID, "13800138000", SmsTemplateEnum.REGISTER);

        assertThat(code).matches("\\d{6}");
        ArgumentCaptor<SmsRecord> recordCaptor = ArgumentCaptor.forClass(SmsRecord.class);
        verify(smsRecordRepository).save(recordCaptor.capture());
        assertThat(recordCaptor.getValue().getStatus()).isEqualTo(-1);
        assertThat(recordCaptor.getValue().getCreateTime()).isNotNull();
        verify(cacheService, never()).del(any(String[].class));
    }

    /**
     * 通用消息厂商失败同样保留占位，失败结果仍必须落库。
     */
    @Test
    void sendMessageProviderFailureKeepsQuotaAndPersistsRecord() {
        mockTenantRuntime();
        mockAvailableQuota();
        SmsResult result = SmsResult.builder().isSuccess(false).response("provider-failed").build();
        when(smsSender.sendSms(any(SendSmsReq.class))).thenReturn(result);

        SmsRecord response = smsApiService.sendMessage(TENANT_ID, messageRequest());

        assertThat(response.getStatus()).isEqualTo(-1);
        assertThat(response.getSmsResult()).isEqualTo("provider-failed");
        verify(smsRecordRepository).save(any(SmsRecord.class));
        verify(cacheService, never()).del(any(String[].class));
    }

    /**
     * 厂商调用抛出异常时，一分钟占位同样不能释放。
     */
    @Test
    void sendMessageProviderExceptionKeepsQuota() {
        mockTenantRuntime();
        mockAvailableQuota();
        doThrow(new IllegalStateException("provider-error"))
                .when(smsSender).sendSms(any(SendSmsReq.class));

        assertThatRuntimeException()
                .isThrownBy(() -> smsApiService.sendMessage(TENANT_ID, messageRequest()))
                .withMessage("provider-error");

        verify(cacheService, never()).del(any(String[].class));
        verify(smsRecordRepository, never()).save(any(SmsRecord.class));
    }

    /**
     * 一分钟内重复使用同一手机号的通用请求，不能重复调用厂商或重复落库。
     */
    @Test
    void sendMessageRejectsSamePhoneWithinQuota() {
        mockTenantRuntime();
        when(cacheService.setIfAbsent(RATE_LIMIT_KEY, "1", RATE_LIMIT_TTL)).thenReturn(false);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> smsApiService.sendMessage(TENANT_ID, messageRequest()))
                .withMessage("短信已发送，1分钟内同一手机号只能发送一次，请稍后再试。");

        verifyNoInteractions(smsSender, smsRecordRepository);
    }

    /**
     * 批量请求中后一个手机号已受限时，本次新占位的手机号必须回退，避免未发送号码被误锁。
     */
    @Test
    void sendMessageReleasesPartialQuotaWhenAnotherPhoneIsLimited() {
        mockTenantRuntime();
        String firstPhoneKey = "tenant-a:sms:send-rate-limit:13800138000";
        String secondPhoneKey = "tenant-a:sms:send-rate-limit:13900139000";
        when(cacheService.setIfAbsent(firstPhoneKey, "1", RATE_LIMIT_TTL)).thenReturn(true);
        when(cacheService.setIfAbsent(secondPhoneKey, "1", RATE_LIMIT_TTL)).thenReturn(false);
        SmsSendDTO request = messageRequest();
        request.setPhones(phones("13800138000", "13900139000"));

        assertThatIllegalArgumentException()
                .isThrownBy(() -> smsApiService.sendMessage(TENANT_ID, request))
                .withMessage("短信已发送，1分钟内同一手机号只能发送一次，请稍后再试。");

        verify(cacheService).del(firstPhoneKey);
        verifyNoInteractions(smsSender, smsRecordRepository);
    }

    /**
     * 手机号先去除首尾空白并去重，再按同一键占位，防止同号改写绕过频控。
     */
    @Test
    void sendMessageNormalizesAndDeduplicatesPhonesBeforeReservingQuota() {
        mockTenantRuntime();
        mockAvailableQuota();
        SmsResult result = SmsResult.builder().isSuccess(true).response("provider-ok").build();
        when(smsSender.sendSms(any(SendSmsReq.class))).thenReturn(result);
        SmsSendDTO request = messageRequest();
        request.setPhones(phones(" 13800138000 ", "13800138000"));

        smsApiService.sendMessage(TENANT_ID, request);

        verify(cacheService, times(1)).setIfAbsent(RATE_LIMIT_KEY, "1", RATE_LIMIT_TTL);
        ArgumentCaptor<SendSmsReq> requestCaptor = ArgumentCaptor.forClass(SendSmsReq.class);
        verify(smsSender).sendSms(requestCaptor.capture());
        assertThat(requestCaptor.getValue().getPhones()).containsExactly("13800138000");
    }

    /**
     * 厂商返回失败时，发送失败结果仍必须落库用于管理端排查。
     */
    @Test
    void sendMessagePersistsProviderFailure() {
        mockTenantRuntime();
        mockAvailableQuota();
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

    /**
     * 验证码发送成功后写入验证码缓存，发送记录同样必须有创建时间。
     */
    @Test
    void sendVerificationCodeCachesCodeAfterProviderSuccess() {
        mockTenantRuntime();
        mockAvailableQuota();
        SmsResult result = SmsResult.builder().isSuccess(true).response("provider-ok").build();
        when(smsSender.sendSms(any(SendSmsReq.class))).thenReturn(result);

        String code = smsApiService.sendVerificationCode(TENANT_ID, "13800138000", SmsTemplateEnum.REGISTER);

        assertThat(code).matches("\\d{6}");
        ArgumentCaptor<String> cacheKeyCaptor = ArgumentCaptor.forClass(String.class);
        verify(cacheService).set(cacheKeyCaptor.capture(), eq(code), eq(RATE_LIMIT_TTL));
        assertThat(cacheKeyCaptor.getValue()).isEqualTo(
                "tenant-a:sms:13800138000:" + SmsTemplateEnum.REGISTER.name());
    }

    /**
     * 租户ID为空或空白时必须回退 master 默认短信运行时，与SDK缺省租户契约闭环。
     */
    @Test
    void resolvesMasterSmsRuntimeWhenTenantIdIsBlank() {
        SmsTemplate template = new SmsTemplate()
                .setTemplateName("注册验证码")
                .setProviderTemplateId("PROVIDER_REGISTER")
                .setContentTemplate("【测试】验证码：{}");
        tenantSmsService = new TenantSmsService(smsSender, signedProperties(), "master",
                smsTemplateRepository, 1L, 1L);
        when(tenantSmsClientProvider.get("master")).thenReturn(tenantSmsService);
        when(smsTemplateRepository.getEnabledByConfigIdAndTemplateCode(eq(1L), anyString())).thenReturn(template);
        when(cacheService.setIfAbsent(anyString(), any(), eq(RATE_LIMIT_TTL))).thenReturn(true);
        when(smsSender.sendSms(any(SendSmsReq.class)))
                .thenReturn(SmsResult.builder().isSuccess(true).response("provider-ok").build());

        smsApiService.sendMessage(null, messageRequest());
        smsApiService.sendVerificationCode("  ", "13800138000", SmsTemplateEnum.REGISTER);

        verify(tenantSmsClientProvider, times(2)).get("master");
        verify(tenantSmsClientProvider, never()).get(eq(TENANT_ID));
    }

    /**
     * 构造通用短信发送请求。
     */
    private SmsSendDTO messageRequest() {
        SmsSendDTO request = new SmsSendDTO();
        request.setRequestId("request-1");
        request.setSmsTemplate(SmsTemplateEnum.REGISTER.name());
        request.setPhones(phones("13800138000"));
        TreeMap<String, Object> params = new TreeMap<>();
        params.put("code", "9527");
        request.setTemplateParams(params);
        return request;
    }

    private void mockTenantRuntime() {
        SmsTemplate template = new SmsTemplate()
                .setTemplateName("注册验证码")
                .setProviderTemplateId("PROVIDER_REGISTER")
                .setContentTemplate("【测试】验证码：{}");
        tenantSmsService = new TenantSmsService(smsSender, signedProperties(), TENANT_ID,
                smsTemplateRepository, 1L, 1L);
        when(tenantSmsClientProvider.get(TENANT_ID)).thenReturn(tenantSmsService);
        when(smsTemplateRepository.getEnabledByConfigIdAndTemplateCode(eq(1L), anyString())).thenReturn(template);
    }

    private SmsProperties signedProperties() {
        SmsProperties properties = new SmsProperties();
        properties.setSign("测试签名");
        return properties;
    }

    private void mockAvailableQuota() {
        when(cacheService.setIfAbsent(anyString(), any(), eq(RATE_LIMIT_TTL))).thenReturn(true);
    }

    private LinkedHashSet<String> phones(String... values) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String value : values) {
            result.add(value);
        }
        return result;
    }

}
