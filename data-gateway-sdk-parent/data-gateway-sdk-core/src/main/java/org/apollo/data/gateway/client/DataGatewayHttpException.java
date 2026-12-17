package org.apollo.data.gateway.client;

/**
 * 数据网关 HTTP 调用异常。
 */
public class DataGatewayHttpException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int statusCode;

    private final String responseBody;

    /**
     * 创建携带 HTTP 状态码和响应体的异常。
     *
     * @param message 异常消息
     * @param statusCode HTTP 状态码
     * @param responseBody 响应体
     */
    public DataGatewayHttpException(String message, int statusCode, String responseBody) {
        super(message);
        this.statusCode = statusCode;
        this.responseBody = responseBody;
    }

    /**
     * 创建携带原因的异常。
     *
     * @param message 异常消息
     * @param cause 异常原因
     */
    public DataGatewayHttpException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = -1;
        this.responseBody = null;
    }

    /**
     * 获取 HTTP 状态码。
     *
     * @return HTTP 状态码，非 HTTP 错误时返回 {@code -1}
     */
    public int getStatusCode() {
        return statusCode;
    }

    /**
     * 获取原始响应体。
     *
     * @return 原始响应体，不可用时返回 {@code null}
     */
    public String getResponseBody() {
        return responseBody;
    }
}
