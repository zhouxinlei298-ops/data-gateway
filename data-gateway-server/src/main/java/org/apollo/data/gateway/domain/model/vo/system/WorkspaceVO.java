package org.apollo.data.gateway.domain.model.vo.system;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * description: 工作台VO对象
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-03-09 09:41:34
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "工作台VO对象")
public class WorkspaceVO implements Serializable {

    private static final long serialVersionUID = -5938030004316898158L;
    @Schema(description = "模型数量")
    private Long apiModelCount;

    @Schema(description = "应用数量")
    private Long appCount;

    @Schema(description = "API数量")
    private Long apiCount;

    @Schema(description = "任务数量")
    private Long taskCount;

}
