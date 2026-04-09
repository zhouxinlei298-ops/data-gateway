package org.apollo.data.gateway.domain.model.dto.task;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * <p>
 * 数据转换任务实例查询DTO对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "TransformTaskInstanceQueryDTO", description = "数据转换任务实例查询DTO对象")
public class TransformTaskInstanceQueryDTO implements Serializable {

    private static final long serialVersionUID = -8321388370475329543L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "任务唯一标识")
    private String taskId;

    @ApiModelProperty(value = "请求URL")
    private String requestUrl;

    @ApiModelProperty(value = "源解密数据")
    private String sourceDecryptData;

    @ApiModelProperty(value = "状态：1-待处理，2-处理中，3-成功，4-失败")
    private Integer status;

    @ApiModelProperty("年月范围查询")
    private LocalDate[] monthRange;


}
