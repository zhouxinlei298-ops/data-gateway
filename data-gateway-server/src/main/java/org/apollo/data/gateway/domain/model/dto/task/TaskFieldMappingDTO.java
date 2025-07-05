package org.apollo.data.gateway.domain.model.dto.task;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * description: 数据转换任务字段映射对象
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
@ApiModel(value = "TaskFieldMappingDTO", description = "数据转换任务字段映射对象")
public class TaskFieldMappingDTO implements Serializable {

    private static final long serialVersionUID = 806209986383321746L;
    @ApiModelProperty("源API请求字段定义ID")
    private Long sourceFieldId;

    @ApiModelProperty("源API请求字段编码")
    private String sourceFieldCode;

    @ApiModelProperty("源API请求字段名称")
    private String sourceFieldName;

    @ApiModelProperty("目标API请求字段定义ID")
    private Long targetFieldId;

    @ApiModelProperty("目标API请求字段编码")
    private String targetFieldCode;

    @ApiModelProperty("目标API请求字段编码")
    private String targetFieldName;
}
