package org.apollo.data.gateway.infrastructure.framework.context;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.github.sparkzxl.core.constant.BaseContextConstants;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.spring.SpringContextUtils;
import com.github.sparkzxl.core.support.LoginExpireException;
import com.github.sparkzxl.web.interceptor.DefaultInnerInterceptorFactory;
import com.github.sparkzxl.web.interceptor.HttpRequestInterceptor;
import com.github.sparkzxl.web.properties.InterceptorProperties;
import com.github.sparkzxl.web.properties.WebProperties;
import com.github.sparkzxl.web.support.DefaultExceptionHandler;
import com.github.sparkzxl.web.support.ResponseResultAdvice;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.application.service.context.LoginUserContextManager;
import org.apollo.data.gateway.application.service.system.SmsConfigService;
import org.apollo.data.gateway.application.service.system.SmsRecordService;
import org.apollo.data.gateway.application.service.system.SmsTemplateService;
import org.apollo.data.gateway.application.service.system.TenantSmsConfigService;
import org.apollo.data.gateway.domain.model.vo.system.SmsConfigVO;
import org.apollo.data.gateway.domain.repository.system.TenantInfoRepository;
import org.apollo.data.gateway.domain.service.context.TenantContextService;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import org.apollo.data.gateway.infrastructure.entity.system.TenantInfo;
import org.apollo.data.gateway.infrastructure.framework.config.ManagementWebConfiguration;
import org.apollo.data.gateway.interfaces.controller.system.SmsConfigController;
import org.apollo.data.gateway.interfaces.controller.system.SmsTemplateController;
import org.apollo.data.gateway.interfaces.controller.system.TenantSmsConfigController;
import org.apollo.data.gateway.interfaces.controller.oauth.TenantContextController;
import org.apollo.data.gateway.interfaces.controller.system.SmsRecordController;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 管理面登录与租户上下文边界测试，加载生产 MVC 配置、控制器、响应包装和异常处理。
 *
 * <p>
 * 使用测试登录服务和业务服务，不连接缓存、业务数据库或真实账号；SPI 列表刻意不加载 preAuth。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see ManagementWebConfiguration
 */
@SpringJUnitConfig(ManagementAuthenticationIntegrationTest.TestConfiguration.class)
@WebAppConfiguration
class ManagementAuthenticationIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private LoginUserContextManager loginUsers;

    @Autowired
    private SmsConfigService configs;

    @Autowired
    private SmsTemplateService templates;

    @Autowired
    private TenantSmsConfigService mounts;

    @Autowired
    private SmsRecordService records;

    @Autowired
    private TenantInfoRepository tenants;

    private ApplicationContext previousSpringContext;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        previousSpringContext = SpringContextUtils.getApplicationContext();
        new SpringContextUtils().setApplicationContext(context);
        reset(loginUsers, configs, templates, mounts, records, tenants);
        when(tenants.getByTenantId("master"))
            .thenReturn(new TenantInfo().setTenantId("master").setName("主租户").setStatus(true));
        RequestLocalContextHolder.remove();
        FilterRegistrationBean<?> registration = context.getBean("managementContextFilter",
                FilterRegistrationBean.class);
        mvc = MockMvcBuilders.webAppContextSetup(context)
            .addFilter(registration.getFilter(), registration.getUrlPatterns().toArray(String[]::new))
            .build();
    }

    @AfterEach
    void cleanUp() {
        RequestLocalContextHolder.remove();
        new SpringContextUtils().setApplicationContext(previousSpringContext);
    }

    /**
     * 四种管理资源均不能在缺少 Authorization 时调用业务服务。
     *
     * @param resource 待验证的短信管理资源路径
     */
    @ParameterizedTest
    @ValueSource(strings = { "sms-config", "sms-template", "tenant-sms-config", "sms-record" })
    void rejectsUnauthenticatedResourceQueries(String resource) throws Exception {
        mvc.perform(post("/admin/" + resource + "/list").contentType("application/json").content("{}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(401));
        verifyNoInteractions(loginUsers, configs, templates, mounts, records);
        assertContextIsEmpty();
    }

    /**
     * 新增入口在 DTO 校验或业务执行之前先拒绝匿名调用。
     *
     * @param resource 可写管理资源路径
     */
    @ParameterizedTest
    @ValueSource(strings = { "sms-config", "sms-template", "tenant-sms-config" })
    void rejectsUnauthenticatedWrites(String resource) throws Exception {
        mvc.perform(post("/admin/" + resource + "/save").contentType("application/json").content("{}"))
            .andExpect(jsonPath("$.code").value(401));
        verifyNoInteractions(configs, templates, mounts, records);
        assertContextIsEmpty();
    }

    /**
     * 模板业务编码选项也属于受保护的管理入口。
     */
    @Test
    void rejectsUnauthenticatedBusinessCodes() throws Exception {
        mvc.perform(get("/admin/sms-template/business-codes")).andExpect(jsonPath("$.code").value(401));
        assertContextIsEmpty();
    }

    /**
     * 空凭据、错误认证方案和内部含空白的 token 均不得查询登录缓存。
     *
     * @param authorization 待拒绝的 Authorization 内容
     */
    @ParameterizedTest
    @ValueSource(strings = { "", " ", "Bearer", "Bearer ", "Basic token", "Bearer bad token" })
    void rejectsMalformedCredentials(String authorization) throws Exception {
        mvc.perform(get("/admin/sms-config/getById").param("id", "1").header("Authorization", authorization))
            .andExpect(jsonPath("$.code").value(401));
        verifyNoInteractions(loginUsers, configs);
        assertContextIsEmpty();
    }

    /**
     * 多个认证头存在解析歧义，即使其中一个有效也不得尝试验证。
     */
    @Test
    void rejectsMultipleAuthorizationHeaders() throws Exception {
        mvc.perform(get("/admin/sms-config/getById").param("id", "1")
            .header("Authorization", "Bearer test-token", "Bearer another-token"))
            .andExpect(jsonPath("$.code").value(401));
        verifyNoInteractions(loginUsers, configs);
        assertContextIsEmpty();
    }

    /**
     * 缓存记录必须具备有效身份且处于启用状态。
     *
     * @param state 缓存记录的无效状态
     */
    @ParameterizedTest
    @ValueSource(strings = { "missing-user", "missing-id", "disabled", "missing-status", "missing-tenant" })
    void rejectsInvalidCachedUser(String state) throws Exception {
        LoginUserInfo cachedUser = user();
        switch (state) {
            case "missing-user" -> cachedUser = null;
            case "missing-id" -> cachedUser.setId(null);
            case "disabled" -> cachedUser.setStatus(false);
            case "missing-status" -> cachedUser.setStatus(null);
            case "missing-tenant" -> cachedUser.setTenantId(null);
            default -> throw new IllegalArgumentException(state);
        }
        when(loginUsers.getUser("test-token")).thenReturn(cachedUser);
        mvc.perform(get("/admin/sms-config/getById").param("id", "1").header("Authorization", "Bearer test-token"))
            .andExpect(jsonPath("$.code").value(401));
        verifyNoInteractions(configs);
        assertContextIsEmpty();
    }

    /**
     * 即使下游在到达 MVC 之前失败，过滤器也须清除旧身份和本次请求写入的身份。
     */
    @Test
    void clearsContextWhenDownstreamFailsBeforeMvc() {
        FilterRegistrationBean<?> registration = context.getBean("managementContextFilter",
                FilterRegistrationBean.class);
        RequestLocalContextHolder.setUserId(999L);
        ServletException failure = new ServletException("test-downstream-failure");
        assertThatThrownBy(() -> registration.getFilter()
            .doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), (request, response) -> {
                assertContextIsEmpty();
                RequestLocalContextHolder.setUserId(7L);
                throw failure;
            })).isSameAs(failure);
        assertContextIsEmpty();
    }

    /**
     * 过期凭据沿用现有登录异常响应，不能调用业务服务。
     */
    @Test
    void rejectsExpiredToken() throws Exception {
        when(loginUsers.getUser("expired-test-token")).thenThrow(new LoginExpireException());
        mvc.perform(get("/admin/sms-config/getById").param("id", "1")
            .header("Authorization", "Bearer expired-test-token")).andExpect(jsonPath("$.code").value(401));
        verifyNoInteractions(configs);
        assertContextIsEmpty();
    }

    /**
     * 缓存故障不得回退到请求头中的用户身份或放行控制器。
     */
    @Test
    void cacheFailureCannotBypassAuthentication() throws Exception {
        when(loginUsers.getUser("test-token")).thenThrow(new IllegalStateException("test-cache-unavailable"));
        mvc.perform(get("/admin/sms-config/getById").param("id", "1")
            .header("Authorization", "Bearer test-token").header(BaseContextConstants.JWT_KEY_USER_ID, "999"))
            .andExpect(jsonPath("$.success").value(false));
        verifyNoInteractions(configs);
        assertContextIsEmpty();
    }

    /**
     * 有效的非特定账号也可管理，审计身份必须覆盖伪造头，且请求结束后清理上下文。
     */
    @Test
    void authenticatedUserOverridesSpoofedAuditHeaders() throws Exception {
        when(loginUsers.getUser("test-token")).thenReturn(user());
        when(configs.getById(1L)).thenAnswer(invocation -> {
            assertThat(RequestLocalContextHolder.getUserId(Long.class)).isEqualTo(7L);
            assertThat(RequestLocalContextHolder.getAccount()).isEqualTo("test-manager");
            assertThat(RequestLocalContextHolder.getName()).isEqualTo("test-name");
            assertThat(RequestLocalContextHolder.getToken()).isEqualTo("test-token");
            assertThat(RequestLocalContextHolder.getTenantId()).isEqualTo("master");
            return new SmsConfigVO().setId(1L).setConfigCode("test-config");
        });
        mvc.perform(get("/admin/sms-config/getById").param("id", "1")
            .header("Authorization", "Bearer test-token").header(BaseContextConstants.JWT_KEY_USER_ID, "999")
            .header(BaseContextConstants.JWT_KEY_ACCOUNT, "spoofed-account").header("tenantId", "spoofed-tenant"))
            .andExpect(jsonPath("$.code").value(200)).andExpect(jsonPath("$.result.configCode").value("test-config"));
        verify(configs).getById(1L);
        assertContextIsEmpty();
    }

    /**
     * 兼容既有客户端直接提交原始 token，但仍必须通过登录服务验证。
     */
    @Test
    void supportsLegacyRawToken() throws Exception {
        when(loginUsers.getUser("test-token")).thenReturn(user());
        when(configs.getById(1L)).thenReturn(new SmsConfigVO().setId(1L));
        mvc.perform(get("/admin/sms-config/getById").param("id", "1").header("Authorization", "test-token"))
            .andExpect(jsonPath("$.code").value(200));
        verify(loginUsers).getUser("test-token");
        assertContextIsEmpty();
    }

    /**
     * 业务服务抛出异常后也不应在复用线程中保留登录信息。
     */
    @Test
    void clearsContextAfterControllerFailure() throws Exception {
        when(loginUsers.getUser("test-token")).thenReturn(user());
        when(configs.getById(1L)).thenThrow(new IllegalArgumentException("test-business-failure"));
        mvc.perform(get("/admin/sms-config/getById").param("id", "1")
            .header("Authorization", "Bearer test-token")).andExpect(jsonPath("$.success").value(false));
        assertContextIsEmpty();
    }

    /**
     * 下载入口必须校验登录，不能因为其响应不是 JSON 而漏掉保护。
     */
    @Test
    void rejectsUnauthenticatedExport() throws Exception {
        mvc.perform(post("/admin/sms-record/export").contentType("application/json").content("{}"))
            .andExpect(jsonPath("$.code").value(401));
        verifyNoInteractions(records);
        assertContextIsEmpty();
    }

    /**
     * 有效登录可下载 CSV，响应包装不能替换其媒体类型或追加 JSON。
     */
    @Test
    void authenticatedExportPreservesCsvResponse() throws Exception {
        when(loginUsers.getUser("test-token")).thenReturn(user());
        doAnswer(invocation -> {
            HttpServletResponse response = invocation.getArgument(1);
            response.setContentType("text/csv;charset=UTF-8");
            response.getWriter().write("id,title\r\n1,test\r\n");
            response.getWriter().flush();
            return null;
        }).when(records).exportData(any(), any());
        mvc.perform(post("/admin/sms-record/export").contentType("application/json").content("{}")
            .header("Authorization", "Bearer test-token"))
            .andExpect(content().contentTypeCompatibleWith("text/csv"))
            .andExpect(content().string("id,title\r\n1,test\r\n"));
        assertContextIsEmpty();
    }

    /**
     * 独立注册不得意外保护数据面、登录接口或其他资源。
     */
    @Test
    void doesNotChangeUnrelatedRoutes() throws Exception {
        mvc.perform(get("/test/public")).andExpect(status().isOk()).andExpect(jsonPath("ok").value(true));
        verifyNoInteractions(loginUsers);
    }

    /**
     * 上下文查询从服务端会话读取，忽略浏览器伪造的 Header 和参数。
     */
    @Test
    void contextTenantUsesServerSession() throws Exception {
        when(loginUsers.getUser("test-token")).thenReturn(user());
        mvc.perform(get("/oauth/context-tenant").header("Authorization", "Bearer test-token")
            .header("tenantId", "forged").param("tenantId", "forged"))
            .andExpect(jsonPath("$.result.tenantId").value("master"))
            .andExpect(content().contentTypeCompatibleWith("application/json"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                .string("Cache-Control", "no-store"));
        assertContextIsEmpty();
    }

    /**
     * 新增会话接口必须在匿名时拒绝访问。
     */
    @Test
    void tenantEndpointsRequireLogin() throws Exception {
        mvc.perform(get("/oauth/context-tenant")).andExpect(jsonPath("$.code").value(401));
        mvc.perform(post("/oauth/change-tenant").contentType("application/json").content("{\"tenantId\":\"other\"}"))
            .andExpect(jsonPath("$.code").value(401));
        verifyNoInteractions(loginUsers);
        assertContextIsEmpty();
    }

    /**
     * 切换成功后，下一个请求从更新后的登录记录恢复新租户。
     */
    @Test
    void changeTenantPersistsForSubsequentRequests() throws Exception {
        LoginUserInfo session = user();
        when(loginUsers.getUser("test-token")).thenReturn(session);
        when(tenants.getByTenantId("other"))
            .thenReturn(new TenantInfo().setTenantId("other").setName("其他租户").setStatus(true));
        doAnswer(invocation -> {
            session.setTenantId(invocation.getArgument(1));
            return null;
        }).when(loginUsers).changeTenant("test-token", "other");
        mvc.perform(post("/oauth/change-tenant").header("Authorization", "Bearer test-token")
            .contentType("application/json")
            .content("{\"tenantId\":\"other\"}")).andExpect(jsonPath("$.result.tenantId").value("other"));
        mvc.perform(
                get("/oauth/context-tenant").header("Authorization", "Bearer test-token").header("tenantId", "master"))
            .andExpect(jsonPath("$.result.tenantId").value("other"));
        assertContextIsEmpty();
    }

    /**
     * 目标租户缺失、禁用或过期时不能更新登录缓存。
     *
     * @param state 不可用目标的状态
     */
    @ParameterizedTest
    @ValueSource(strings = { "missing", "disabled", "expired" })
    void rejectsUnavailableTargetTenant(String state) throws Exception {
        when(loginUsers.getUser("test-token")).thenReturn(user());
        TenantInfo target = new TenantInfo().setTenantId("other").setStatus(!state.equals("disabled"));
        if (state.equals("expired")) target.setExpirationDateTime(LocalDateTime.now().minusSeconds(1));
        when(tenants.getByTenantId("other")).thenReturn(state.equals("missing") ? null : target);
        mvc.perform(post("/oauth/change-tenant").header("Authorization", "Bearer test-token")
            .contentType("application/json").content("{\"tenantId\":\"other\"}"))
            .andExpect(jsonPath("$.success").value(false));
        org.mockito.Mockito.verify(loginUsers, org.mockito.Mockito.never()).changeTenant(any(), any());
        assertContextIsEmpty();
    }

    /**
     * 旧租户禁用后拒绝管理操作，但允许切换到可用租户恢复管理上下文。
     */
    @Test
    void disabledCurrentTenantCanOnlySwitchToAvailableTenant() throws Exception {
        when(loginUsers.getUser("test-token")).thenReturn(user());
        when(tenants.getByTenantId("master")).thenReturn(new TenantInfo().setTenantId("master").setStatus(false));
        when(tenants.getByTenantId("other")).thenReturn(new TenantInfo().setTenantId("other").setStatus(true));
        mvc.perform(get("/admin/sms-config/getById").param("id", "1").header("Authorization", "Bearer test-token"))
            .andExpect(jsonPath("$.success").value(false));
        verifyNoInteractions(configs);
        mvc.perform(post("/oauth/change-tenant").header("Authorization", "Bearer test-token")
            .contentType("application/json").content("{\"tenantId\":\"other\"}"))
            .andExpect(jsonPath("$.result.tenantId").value("other"));
        verify(loginUsers).changeTenant("test-token", "other");
        assertContextIsEmpty();
    }

    /**
     * 既有 SPI preAuth 入口同样执行统一的身份与服务端租户恢复逻辑。
     */
    @Test
    void existingSpiUsesUnifiedPreAuth() throws Exception {
        when(loginUsers.getUser("test-token")).thenReturn(user());
        WebProperties web = new WebProperties();
        InterceptorProperties preAuth = new InterceptorProperties();
        preAuth.setName("preAuth");
        web.setInterceptorConfigList(List.of(preAuth));
        HttpRequestInterceptor configured = new HttpRequestInterceptor(new DefaultInnerInterceptorFactory(web));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin/sms-config/list");
        request.addHeader("Authorization", "Bearer test-token");
        request.addHeader("tenantId", "forged");
        try {
            assertThat(configured.preHandle(request, new MockHttpServletResponse(), new Object())).isTrue();
            assertThat(RequestLocalContextHolder.getTenantId()).isEqualTo("master");
            assertThat(RequestLocalContextHolder.getUserId(Long.class)).isEqualTo(7L);
        }
        finally {
            RequestLocalContextHolder.remove();
        }
        assertContextIsEmpty();
    }

    private LoginUserInfo user() {
        LoginUserInfo user = new LoginUserInfo();
        user.setId(7L);
        user.setUsername("test-manager");
        user.setName("test-name");
        user.setStatus(true);
        user.setTenantId("master");
        return user;
    }

    private void assertContextIsEmpty() {
        assertThat(RequestLocalContextHolder.getLocalMap()).isEmpty();
    }

    /**
     * 只加载 MVC 基础设施及短信管理控制器，所有外部依赖均使用测试替身。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     * @see ManagementWebConfiguration
     */
    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({ ManagementWebConfiguration.class, TenantContextService.class, DefaultExceptionHandler.class,
            ResponseResultAdvice.class })
    static class TestConfiguration implements WebMvcConfigurer {

        @Bean
        TenantInfoRepository tenants() {
            return mock(TenantInfoRepository.class);
        }

        @Bean
        TenantContextController tenantController(TenantContextService service) {
            return new TenantContextController(service);
        }

        @Bean
        LoginUserContextManager loginUsers() {
            return mock(LoginUserContextManager.class);
        }

        @Bean
        SmsConfigService configs() {
            return mock(SmsConfigService.class);
        }

        @Bean
        SmsTemplateService templates() {
            return mock(SmsTemplateService.class);
        }

        @Bean
        TenantSmsConfigService mounts() {
            return mock(TenantSmsConfigService.class);
        }

        @Bean
        SmsRecordService records() {
            return mock(SmsRecordService.class);
        }

        @Bean
        SmsConfigController configController(SmsConfigService service) {
            return new SmsConfigController(service);
        }

        @Bean
        SmsTemplateController templateController(SmsTemplateService service) {
            return new SmsTemplateController(service);
        }

        @Bean
        TenantSmsConfigController mountController(TenantSmsConfigService service) {
            return new TenantSmsConfigController(service);
        }

        @Bean
        SmsRecordController recordController(SmsRecordService service) {
            return new SmsRecordController(service);
        }

        @Bean
        PublicController publicController() {
            return new PublicController();
        }

        /**
         * 加载生产框架的默认请求头上下文拦截器，但刻意不配置可选的 preAuth。
         *
         * @param registry 测试 MVC 拦截器注册表
         */
        @Override
        public void addInterceptors(InterceptorRegistry registry) {
            registry.addInterceptor(new HttpRequestInterceptor(new DefaultInnerInterceptorFactory(new WebProperties())))
                .order(Ordered.HIGHEST_PRECEDENCE)
                .addPathPatterns("/**");
        }

    }

    /**
     * 用于确认短信管理固定保护不会扩大到其他接口的测试控制器。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     */
    @RestController
    static class PublicController {

        /**
         * 返回不依赖登录状态的测试结果。
         *
         * @return 固定成功标记
         */
        @GetMapping("/test/public")
        public Map<String, Boolean> publicResult() {
            return Map.of("ok", true);
        }

    }

}
