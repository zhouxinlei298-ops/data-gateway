package org.apollo.data.gateway.infrastructure.framework.filter;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.signature.RequestSignatureVerifyExecutor;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.web.ServletServerHttpRequestAdapter;
import org.apollo.gateway.common.constant.GatewaySignatureConstant;
import org.apollo.gateway.common.entity.ApplicationData;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 短信开放接口 Spark Signature v1 校验过滤器。
 *
 * <p>应用已登记签名配置时必须验签；未登记签名配置的应用保持旧的无签名访问语义，
 * 便于消费方按应用逐步升级。</p>
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
@Component
public class SmsRequestSignatureVerifyFilter extends OncePerRequestFilter implements Ordered {

    private final ApplicationRepository applicationRepository;

    private final RequestSignatureVerifyExecutor signatureVerifyExecutor;

    /**
     * 创建短信签名校验过滤器。
     *
     * @param applicationRepository 应用登记查询仓储
     * @param signatureVerifyExecutor Spark Signature 验签执行器
     */
    public SmsRequestSignatureVerifyFilter(ApplicationRepository applicationRepository,
            RequestSignatureVerifyExecutor signatureVerifyExecutor) {
        this.applicationRepository = applicationRepository;
        this.signatureVerifyExecutor = signatureVerifyExecutor;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String appId = request.getHeader("appId");
        if (!StringUtils.hasText(appId)) {
            filterChain.doFilter(request, response);
            return;
        }

        ApplicationData applicationData = applicationRepository.getApplicationDataByAppId(appId);
        if (applicationData == null || isLegacyUnsignedApplication(applicationData)) {
            filterChain.doFilter(request, response);
            return;
        }

        ApplicationAPIData applicationApiData = new ApplicationAPIData();
        applicationApiData.setApplicationData(applicationData);
        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(null,
                new ServletServerHttpRequestAdapter(request), null);
        Object rawRequestBody = request.getAttribute(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY);
        if (rawRequestBody != null) {
            exchange.getAttributes().put(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY, rawRequestBody);
        }
        signatureVerifyExecutor.verify(exchange, applicationApiData);
        filterChain.doFilter(request, response);
    }

    /**
     * 判断应用是否未启用任何签名能力。
     *
     * @param applicationData 应用登记数据
     * @return 是否为旧版无签名应用
     */
    private boolean isLegacyUnsignedApplication(ApplicationData applicationData) {
        return !StringUtils.hasText(applicationData.getSignAlgorithm())
                && !StringUtils.hasText(applicationData.getAppKey())
                && !StringUtils.hasText(applicationData.getAppSecret())
                && applicationData.getKeyVersion() == null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path == null || !path.startsWith("/sms/");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 200;
    }

}
