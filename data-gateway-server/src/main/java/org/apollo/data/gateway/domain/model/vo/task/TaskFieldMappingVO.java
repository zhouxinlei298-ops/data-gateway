package org.apollo.data.gateway.domain.model.vo.task;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * description: 数据转换任务字段映射VO对象
 *
 * @author zhouxinlei
 * @since 2025-07-05 17:42:08
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "数据转换任务字段映射VO对象")
public class TaskFieldMappingVO implements Serializable {

    private static final long serialVersionUID = 571137372023134293L;
    @Schema(description = "源API请求字段定义ID")
    private Long sourceFieldId;

    @Schema(description = "源API请求字段编码")
    private String sourceFieldCode;

    @Schema(description = "源API请求字段名称")
    private String sourceFieldName;

    @Schema(description = "目标API请求字段定义ID")
    private Long targetFieldId;

    @Schema(description = "目标API请求字段编码")
    private String targetFieldCode;

    @Schema(description = "目标API请求字段编码")
    private String targetFieldName;
}
