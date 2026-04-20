package org.apollo.data.gateway.domain.model.dto.task;

import io.swagger.v3.oas.annotations.media.Schema;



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
@Schema(description = "数据转换任务实例查询DTO对象")
public class TransformTaskInstanceQueryDTO implements Serializable {

    private static final long serialVersionUID = -8321388370475329543L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "任务唯一标识")
    private String taskId;

    @Schema(description = "请求URL")
    private String requestUrl;

    @Schema(description = "源解密数据")
    private String sourceDecryptData;

    @Schema(description = "状态：1-待处理，2-处理中，3-成功，4-失败")
    private Integer status;

    @Schema(description = "年月范围查询")
    private LocalDate[] monthRange;


}
