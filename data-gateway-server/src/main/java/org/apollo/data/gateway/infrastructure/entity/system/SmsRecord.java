package org.apollo.data.gateway.infrastructure.entity.system;

import io.swagger.v3.oas.annotations.media.Schema;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;


import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 短信消息记录
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_sms_record")
@Schema(description = "短信消息记录")
public class SmsRecord implements Serializable {

    private static final long serialVersionUID = -3769840192204077882L;
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "消息标题")
    @TableField("title")
    private String title;

    @Schema(description = "短信模板ID")
    @TableField("type")
    private String type;

    @Schema(description = "短信模板名称")
    @TableField("type_name")
    private String typeName;

    @Schema(description = "短信发送状态(0：待发送,1:已发送,-1:发送失败)")
    @TableField("status")
    private Integer status;

    @Schema(description = "消息体")
    @TableField("context")
    private String context;

    @Schema(description = "模板参数")
    @TableField("template_param")
    private String templateParam;

    @Schema(description = "接收人")
    @TableField("receiver")
    private String receiver;

    @Schema(description = "短信发送结果")
    @TableField("sms_result")
    private String smsResult;

    @Schema(description = "创建时间")
    @TableField("create_time")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @Schema(description = "请求id")
    @TableField(exist = false)
    private String requestId;
}
