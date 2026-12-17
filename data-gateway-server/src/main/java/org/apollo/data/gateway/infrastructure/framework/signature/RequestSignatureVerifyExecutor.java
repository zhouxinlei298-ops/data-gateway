package org.apollo.data.gateway.infrastructure.framework.signature;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.github.sparkzxl.signature.core.CompositeSignatureCredentialResolver;
import com.github.sparkzxl.signature.core.CredentialIdentity;
import com.github.sparkzxl.signature.core.CredentialResolver;
import com.github.sparkzxl.signature.core.CredentialValidity;
import com.github.sparkzxl.signature.core.HeaderField;
import com.github.sparkzxl.signature.core.HmacSha256SignatureAlgorithm;
import com.github.sparkzxl.signature.core.RequestVerifier;
import com.github.sparkzxl.signature.core.SignRequest;
import com.github.sparkzxl.signature.core.SignatureException;
import com.github.sparkzxl.signature.core.SignatureHeaderNames;
import com.github.sparkzxl.signature.core.SignatureProfile;
import com.github.sparkzxl.signature.core.SignatureVerificationAlgorithm;
import com.github.sparkzxl.signature.core.VerificationContext;
import com.github.sparkzxl.signature.core.VerificationCredential;
import com.github.sparkzxl.signature.core.VerificationPolicy;
import io.micrometer.core.instrument.Timer;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.constant.GatewaySignatureConstant;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * V3 请求验签适配器。
 *
 * <p>
 * 协议算法归 Spark Signature；本类提供应用登记、最终请求体字节、精确 URI 和原子 nonce 存储。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData
 */
@Component
public class RequestSignatureVerifyExecutor {

    private final com.github.sparkzxl.signature.core.NonceStore nonceStore;

    private final Clock clock;

    private final SignatureProperties properties;

    private final SignatureMetricsService signatureMetricsService;

    private final CompositeSignatureCredentialResolver credentials;

    private final org.apollo.data.gateway.infrastructure.framework.cache.CredentialReverifySupport reverifySupport;

    /**
     * 创建 RequestSignatureVerifyExecutor 实例。
     *
     * @param nonceStore 用于原子登记 nonce 的防重放存储
     * @param clock 用于验证请求时间窗口的时钟
     * @param properties 验签时间窗口、签名作用域及防重放配置
     * @param signatureMetricsService 验签指标采集服务
     * @param credentials 组合签名凭据来源
     * @param reverifySupport 验签失败回源重验支撑（T3,骨架态开关默认关闭）
     */
    public RequestSignatureVerifyExecutor(com.github.sparkzxl.signature.core.NonceStore nonceStore, Clock clock,
            SignatureProperties properties, SignatureMetricsService signatureMetricsService,
            CompositeSignatureCredentialResolver credentials,
            org.apollo.data.gateway.infrastructure.framework.cache.CredentialReverifySupport reverifySupport) {
        this.nonceStore = nonceStore;
        this.clock = clock;
        this.properties = properties;
        this.signatureMetricsService = signatureMetricsService;
        this.credentials = credentials;
        this.reverifySupport = reverifySupport;
    }

    /**
     * 验证 V3 请求，协议校验或防重放失败时抛出异常并终止过滤器链。
     *
     * @param exchange 包含最终请求字节及业务上下文的服务端交换对象
     * @param applicationApiData 当前请求匹配的应用及 API 配置
     */
    public void verify(ServerApiDataExchange exchange, ApplicationAPIData applicationApiData) {
        verify(exchange, applicationApiData, GatewaySignatureConstant.APP_ID_HEADER);
    }

    /**
     * 验证短信租户签名请求。
     *
     * @param exchange 包含最终请求字节及业务上下文的服务端交换对象
     * @param applicationApiData 当前租户签名配置
     */
    public void verifyTenant(ServerApiDataExchange exchange, ApplicationAPIData applicationApiData) {
        verify(exchange, applicationApiData, GatewaySignatureConstant.SIGNATURE_TENANT_ID_HEADER);
    }

    private void verify(ServerApiDataExchange exchange, ApplicationAPIData applicationApiData,
            String identityHeader) {
        Timer.Sample verifyTimer = signatureMetricsService.startTimer();
        try {
            doVerify(exchange, applicationApiData, identityHeader);
            signatureMetricsService.stopVerifyTimer(verifyTimer, "success");
        }
        catch (DataGatewaySignatureException e) {
            signatureMetricsService.stopVerifyTimer(verifyTimer, "failed");
            signatureMetricsService.recordFailure(e.getSignatureErrorCode());
            throw e;
        }
        catch (RuntimeException e) {
            signatureMetricsService.stopVerifyTimer(verifyTimer, "error");
            signatureMetricsService.recordInternalFailure();
            throw e;
        }
    }

    private void doVerify(ServerApiDataExchange exchange, ApplicationAPIData applicationApiData,
            String identityHeader) {
        ApplicationData applicationData = applicationApiData.getApplicationData();
        validateConfiguration(applicationData);

        byte[] bodyBytes = exchange.getRequiredAttribute(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY);
        String requestAppId = requiredSingleHeader(exchange.getRequest().getHeaders(), identityHeader);
        SignRequest request = new SignRequest(exchange.getRequest().getMethod().name(), exchange.getRequest().getURI(),
                headerFields(exchange.getRequest().getHeaders()), bodyBytes);

        String keyVersion = applicationData.getKeyVersion() == null
                ? "1"
                : String.valueOf(applicationData.getKeyVersion());
        if (!keyVersion.matches("[1-9][0-9]{0,9}")) {
            throw invalid(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
        }
        CredentialIdentity identity;
        try {
            RequestVerifier verifier = new RequestVerifier(profile(),
                    new VerificationContext(credentials, nonceStore, clock),
                    verificationPolicy());
            try {
                identity = verifier.verify(request);
            } catch (SignatureException firstFailure) {
                // 性能优化 T3：缓存命中且验签失败 → 逐出并回源重验一次（改密自愈）；
                // 开关关闭（骨架态）时支撑类直接抛原异常，行为与现状逐字节一致
                identity = reverifySupport.reverifyOnFailure(() -> verifier.verify(request),
                        applicationData.getAppKey(), keyVersion, firstFailure);
            }
        } catch (SignatureException e) {
            throw translate(e);
        }

        // The signed identity is the authorization boundary; the AK identity must match both
        // it and the configuration loaded for the requested resource.
        if (!requestAppId.equals(identity.getAppId()) || !requestAppId.equals(applicationData.getAppId())) {
            throw invalid(DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID);
        }
    }

    private SignatureProfile profile() {
        return new SignatureProfile(new SignatureHeaderNames("X-Spark-Authorization", "X-Spark-"),
                properties.getRegion(), properties.getService());
    }

    private VerificationPolicy verificationPolicy() {
        Duration skew = properties.getTimestampSkew();
        if (skew == null || skew.getSeconds() < 1 || skew.getSeconds() > 900) {
            throw invalid(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
        }
        long maxBodyBytes = properties.getMaxBodySize().toBytes();
        if (maxBodyBytes < 1 || maxBodyBytes > Integer.MAX_VALUE) {
            throw invalid(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
        }
        return new VerificationPolicy((int) skew.getSeconds(), (int) maxBodyBytes);
    }

    private List<HeaderField> headerFields(HttpHeaders httpHeaders) {
        List<HeaderField> fields = new ArrayList<>();
        httpHeaders.forEach((name, values) -> values.forEach(value -> fields.add(new HeaderField(name, value))));
        return fields;
    }

    private String requiredSingleHeader(HttpHeaders headers, String name) {
        List<String> values = headers.get(name);
        if (values == null || values.size() != 1 || !StringUtils.hasText(values.get(0))) {
            throw invalid(DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID);
        }
        return values.get(0);
    }

    private void validateConfiguration(ApplicationData applicationData) {
        boolean configured = applicationData != null && StringUtils.hasText(applicationData.getAppKey())
                && StringUtils.hasText(applicationData.getAppSecret()) && applicationData.getKeyVersion() != null
                && applicationData.getKeyVersion() > 0;
        if (!configured
                || !GatewaySignatureConstant.SPARK1_HMAC_SHA256_ALGORITHM.equals(applicationData.getSignAlgorithm())
                || applicationData.getAppSecret().getBytes(StandardCharsets.UTF_8).length < 32
                || properties.getNonceTtl() == null || properties.getNonceTtl().isZero()
                || properties.getNonceTtl().isNegative() || !StringUtils.hasText(properties.getRegion())
                || !StringUtils.hasText(properties.getService())) {
            throw invalid(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
        }
    }

    private DataGatewaySignatureException translate(SignatureException rejected) {
        DataGatewaySignatureException.ErrorCode errorCode;
        switch (rejected.getErrorCode()) {
            case "RequestTimeTooSkewed":
                errorCode = DataGatewaySignatureException.ErrorCode.SIGNATURE_EXPIRED;
                break;
            case "RequestReplayDetected":
                errorCode = DataGatewaySignatureException.ErrorCode.SIGNATURE_REPLAYED;
                break;
            case "PayloadHashMismatch":
            case "InvalidPayload":
                errorCode = DataGatewaySignatureException.ErrorCode.BODY_DIGEST_INVALID;
                break;
            case "ServiceUnavailable":
                errorCode = DataGatewaySignatureException.ErrorCode.SERVICE_UNAVAILABLE;
                break;
            default:
                errorCode = DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID;
                break;
        }
        return new DataGatewaySignatureException(errorCode);
    }

    private DataGatewaySignatureException invalid(DataGatewaySignatureException.ErrorCode errorCode) {
        return new DataGatewaySignatureException(errorCode);
    }

}
