package org.apollo.data.gateway.entity;

import java.io.Serializable;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * web接口响应结果
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see Serializable
 */
@Setter
@Getter
@Accessors(chain = true)
public class DR<T> implements Serializable {

    private static final long serialVersionUID = 1814643020640157280L;

    private static final int HTTP_OK = 200;

    private static final int HTTP_INTERNAL_ERROR = 500;

    /**
     * 响应编码
     */
    @JsonProperty(index = 1)
    private int code;

    /**
     * 响应信息
     */
    @JsonProperty(index = 2)
    private String message;

    /**
     * 是否成功
     */
    @JsonProperty(index = 3)
    private boolean success;

    /**
     * 响应数据
     */
    @JsonProperty(index = 4)
    private T result;

    /**
     * 异常码
     */
    @JsonProperty(index = 5)
    private String errorCode;

    /**
     * 异常信息
     */
    @JsonProperty(index = 6)
    private String errorMessage;

    /**
     * 附加数据
     */
    @JsonProperty(index = 8)
    private Map<String, Object> extra;

    /**
     * 创建 DR 实例。
     */
    public DR() {
    }

    /**
     * 创建 DR 实例。
     *
     * @param code API 编码
     * @param message 响应提示信息
     * @param result 响应业务数据
     * @param errorCode 业务异常编码
     * @param errorMessage 业务异常描述
     */
    public DR(int code, String message, T result, String errorCode, String errorMessage) {
        this.code = code;
        this.message = message;
        this.success = (code == 200);
        this.result = result;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.extra = new java.util.HashMap<>();
    }

    /**
     * 创建包含业务异常明细的失败响应。
     *
     * @param errorCode 业务异常编码
     * @param errorMessage 业务异常描述
     * @return 包含异常编码和异常描述的失败响应
     */
    public static DR failDetail(String errorCode, String errorMessage) {
        return new DR<>(HTTP_INTERNAL_ERROR, "请求失败", null, errorCode, errorMessage);
    }

}
