package org.apollo.data.gateway.infrastructure.framework.filter;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.repository.system.TenantSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSignature;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.signature.RequestSignatureVerifyExecutor;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.web.ServletServerHttpRequestAdapter;
import org.apollo.gateway.common.constant.GatewaySignatureConstant;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 短信开放接口租户签名校验过滤器。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
@Component
public class SmsRequestSignatureVerifyFilter extends OncePerRequestFilter implements Ordered {

    private final TenantSignatureRepository tenantSignatureRepository;

    private final RequestSignatureVerifyExecutor signatureVerifyExecutor;

    /**
     * 创建短信租户签名校验过滤器。
     *
     * @param tenantSignatureRepository 租户签名仓储
     * @param signatureVerifyExecutor Spark Signature 验签执行器
     */
    public SmsRequestSignatureVerifyFilter(TenantSignatureRepository tenantSignatureRepository,
            RequestSignatureVerifyExecutor signatureVerifyExecutor) {
        this.tenantSignatureRepository = tenantSignatureRepository;
        this.signatureVerifyExecutor = signatureVerifyExecutor;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String tenantId = request.getHeader(GatewaySignatureConstant.SIGNATURE_TENANT_ID_HEADER);
        if (StringUtils.isBlank(tenantId)) {
            // 历史对接未携带租户头；保持跳过策略，避免拦截存量链路。
            filterChain.doFilter(request, response);
            return;
        }

        TenantSignature signature = tenantSignatureRepository.getByTenantId(tenantId);
        if (signature == null) {
            // 租户尚未登记签名时保留无签名迁移入口；禁用或删除的登记必须拒绝。
            filterChain.doFilter(request, response);
            return;
        }
        if (!Boolean.TRUE.equals(signature.getStatus()) || Boolean.TRUE.equals(signature.getIsDelete())) {
            throw new DataGatewaySignatureException(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
        }

        ApplicationData signatureData = new ApplicationData().setTenantId(tenantId).setAppId(tenantId)
            .setSignAlgorithm(signature.getSignAlgorithm())
            .setAppKey(signature.getAccessKeyId())
            .setAppSecret(signature.getAccessKeySecret())
            .setKeyVersion(signature.getKeyVersion());
        ApplicationAPIData applicationApiData = new ApplicationAPIData();
        applicationApiData.setApplicationData(signatureData);
        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(null,
                new ServletServerHttpRequestAdapter(request), null);
        Object rawRequestBody = request.getAttribute(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY);
        if (rawRequestBody != null) {
            exchange.getAttributes().put(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY, rawRequestBody);
        }
        signatureVerifyExecutor.verifyTenant(exchange, applicationApiData);
        filterChain.doFilter(request, response);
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
