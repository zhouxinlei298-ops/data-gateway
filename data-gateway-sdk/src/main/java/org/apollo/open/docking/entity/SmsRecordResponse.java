package org.apollo.open.docking.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * description: 短信消息记录响应对象
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-03-05 14:23:13
 */
@Getter
@Setter
@Accessors(chain = true)
@ApiModel(value = "SmsRecord响应对象", description = "短信消息记录响应对象")
public class SmsRecordResponse implements Serializable {

    private static final long serialVersionUID = -3895218713956601549L;
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("消息标题")
    private String title;

    @ApiModelProperty("短信模板ID")
    private String type;

    @ApiModelProperty("短信模板名称")
    private String typeName;

    @ApiModelProperty("短信发送状态(0：待发送,1:已发送,-1:发送失败)")
    private Integer status;

    @ApiModelProperty("消息体")
    private String context;

    @ApiModelProperty("模板参数")
    private String templateParam;

    @ApiModelProperty("接收人")
    private String receiver;

    @ApiModelProperty("短信发送结果")
    private String smsResult;

    @ApiModelProperty(value = "创建时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @ApiModelProperty(value = "更新时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    @ApiModelProperty(value = "请求id")
    private String requestId;

}
