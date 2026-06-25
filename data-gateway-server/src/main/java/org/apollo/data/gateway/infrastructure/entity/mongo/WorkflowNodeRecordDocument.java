package org.apollo.data.gateway.infrastructure.entity.mongo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工作流节点业务记录 MongoDB 文档。
 *
 * @author zhouxinlei
 * @since 2026-06-24
 */
@Data
@Accessors(chain = true)
@Document(collection = "workflow_node_record")
@Schema(description = "工作流节点业务记录")
public class WorkflowNodeRecordDocument implements Serializable {

    @Serial
    private static final long serialVersionUID = -1474544723388296368L;
    @Schema(description = "主键ID")
    @Id
    private Long id;

    @Schema(description = "租户ID")
    @Indexed
    @Field("tenantId")
    private String tenantId;

    @Schema(description = "工作流实例ID")
    @Indexed
    @Field("workflowInstanceId")
    private String workflowInstanceId;

    @Schema(description = "节点编码")
    @Indexed
    @Field("nodeKey")
    private String nodeKey;

    @Schema(description = "节点名称")
    @Field("nodeName")
    private String nodeName;

    @Schema(description = "节点类型")
    @Field("nodeType")
    private String nodeType;

    @Schema(description = "工作流任务节点实例ID")
    @Indexed
    @Field("workflowNodeInstanceId")
    private Long workflowNodeInstanceId;

    @Schema(description = "转换任务实例ID")
    @Indexed
    @Field("taskInstanceId")
    private Long taskInstanceId;

    @Schema(description = "状态：RUNNING/SUCCESS/FAILED/SKIPPED")
    @Indexed
    @Field("status")
    private String status;

    @Schema(description = "异常码")
    @Field("errorCode")
    private String errorCode;

    @Schema(description = "异常信息")
    @Field("errorMessage")
    private String errorMessage;

    @Schema(description = "开始时间")
    @Field("startedAt")
    private LocalDateTime startedAt;

    @Schema(description = "结束时间")
    @Field("finishedAt")
    private LocalDateTime finishedAt;

    @Schema(description = "创建时间")
    @Field("createdAt")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    @Field("updatedAt")
    private LocalDateTime updatedAt;
}
