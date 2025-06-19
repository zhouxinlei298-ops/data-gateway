package org.apollo.open.docking.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.common.collect.Maps;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.http.HttpStatus;

import java.io.Serializable;
import java.util.Map;

/**
 * description: web接口响应结果
 *
 * @author zhouxinlei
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

    public DR() {
    }

    public DR(int code, String message, T result,
              String errorCode, String errorMessage) {
        this.code = code;
        this.message = message;
        this.success = (code == HttpStatus.OK.value());
        this.result = result;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.extra = Maps.newHashMap();
    }

    public static DR failDetail(String errorCode, String errorMessage) {
        return new DR<>(HTTP_INTERNAL_ERROR, "请求失败", null, errorCode, errorMessage);
    }
}
