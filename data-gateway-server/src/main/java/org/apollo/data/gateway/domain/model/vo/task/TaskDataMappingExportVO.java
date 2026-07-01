package org.apollo.data.gateway.domain.model.vo.task;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 任务数据映射导出VO对象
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
@Schema(description = "任务数据映射导出VO对象")
public class TaskDataMappingExportVO implements Serializable {

    private static final long serialVersionUID = -7967530872473158795L;

    @Schema(description = "API模型编码")
    private String modelCode;

    @Schema(description = "映射名称")
    private String mappingName;

    @Schema(description = "映射类型：request-请求参数，response-响应参数")
    private String mappingType;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;
}
