package org.apollo.data.gateway.domain.model.dto.workflow;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 工作流节点实例查询DTO。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@Accessors(chain = true)
@Schema(description = "工作流节点实例查询DTO")
public class WorkflowInstanceNodeQueryDTO implements Serializable {

    private static final long serialVersionUID = 7918511812594752263L;

    @Schema(description = "工作流实例ID")
    private String workflowInstanceId;

    @Schema(description = "节点编码")
    private String nodeKey;

    @Schema(description = "节点状态")
    private String status;
}
