package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * 短信消息记录DTO对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "短信消息记录DTO对象")
public class SmsRecordDTO implements Serializable {


    private static final long serialVersionUID = 1L;
    private Long id;

    @Schema(description = "消息标题")
    private String title;

    @Schema(description = "短信模板ID")
    private String type;

    @Schema(description = "短信模板名称")
    private String typeName;

    @Schema(description = "短信发送状态(0：待发送,1:已发送,-1:发送失败)")
    private Integer status;

    @Schema(description = "消息体")
    private String context;

    @Schema(description = "模板参数")
    private String templateParam;

    @Schema(description = "接收人")
    private String receiver;

    @Schema(description = "短信发送结果")
    private String smsResult;

    /** 发送时间范围（[开始, 结束]，格式 yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd） */
    private List<String> createTimeList;


}
