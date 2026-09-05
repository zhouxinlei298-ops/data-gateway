package org.apollo.open.docking.entity;

import java.io.Serializable;
import java.util.Map;

/**
 * 数据网关统一响应模型。
 *
 * @param <T> 业务结果类型
 */
public class DR<T> implements Serializable {

    private static final long serialVersionUID = 1814643020640157280L;

    private int code;

    private String message;

    private boolean success;

    private T result;

    private String errorCode;

    private String errorMessage;

    private Map<String, Object> extra;

    /**
     * 创建一个空响应，供反序列化使用。
     */
    public DR() {
    }

    /**
     * 创建数据网关响应。
     *
     * @param code 响应码
     * @param message 响应消息
     * @param result 业务结果
     * @param errorCode 错误编码
     * @param errorMessage 错误详情
     */
    public DR(int code, String message, T result, String errorCode, String errorMessage) {
        this.code = code;
        this.message = message;
        this.success = code == 200;
        this.result = result;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }

    /**
     * 创建带错误详情的失败响应。
     *
     * @param errorCode 错误编码
     * @param errorMessage 错误详情
     * @return 失败响应
     */
    public static DR<Void> failDetail(String errorCode, String errorMessage) {
        return new DR<>(500, "请求失败", null, errorCode, errorMessage);
    }

    /**
     * 获取响应码。
     *
     * @return 响应码
     */
    public int getCode() {
        return code;
    }

    /**
     * 设置响应码。
     *
     * @param code 响应码
     */
    public void setCode(int code) {
        this.code = code;
    }

    /**
     * 获取响应消息。
     *
     * @return 响应消息
     */
    public String getMessage() {
        return message;
    }

    /**
     * 设置响应消息。
     *
     * @param message 响应消息
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * 判断请求是否成功。
     *
     * @return 请求成功时返回 {@code true}
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * 设置请求成功标记。
     *
     * @param success 请求成功标记
     */
    public void setSuccess(boolean success) {
        this.success = success;
    }

    /**
     * 获取业务结果。
     *
     * @return 业务结果
     */
    public T getResult() {
        return result;
    }

    /**
     * 设置业务结果。
     *
     * @param result 业务结果
     */
    public void setResult(T result) {
        this.result = result;
    }

    /**
     * 获取错误编码。
     *
     * @return 错误编码
     */
    public String getErrorCode() {
        return errorCode;
    }

    /**
     * 设置错误编码。
     *
     * @param errorCode 错误编码
     */
    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    /**
     * 获取错误详情。
     *
     * @return 错误详情
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * 设置错误详情。
     *
     * @param errorMessage 错误详情
     */
    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    /**
     * 获取扩展信息。
     *
     * @return 扩展信息
     */
    public Map<String, Object> getExtra() {
        return extra;
    }

    /**
     * 设置扩展信息。
     *
     * @param extra 扩展信息
     */
    public void setExtra(Map<String, Object> extra) {
        this.extra = extra;
    }
}
