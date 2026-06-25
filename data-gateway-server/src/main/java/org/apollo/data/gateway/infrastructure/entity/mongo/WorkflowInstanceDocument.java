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
import java.util.Map;

/**
 * 工作流实例 MongoDB 文档。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@Accessors(chain = true)
@Document(collection = "workflow_instance")
@Schema(description = "工作流实例")
public class WorkflowInstanceDocument implements Serializable {

    @Serial
    private static final long serialVersionUID = -8423912545426147475L;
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

    @Schema(description = "工作流标识")
    @Indexed
    @Field("workflowKey")
    private String workflowKey;

    @Schema(description = "工作流版本")
    @Field("workflowVersion")
    private Integer workflowVersion;

    @Schema(description = "业务类型")
    @Field("bizType")
    private String bizType;

    @Schema(description = "业务类型名称")
    @Field("bizTypeName")
    private String bizTypeName;

    @Schema(description = "业务标识编码")
    @Indexed
    @Field("businessKeyCode")
    private String businessKeyCode;

    @Schema(description = "业务标识名称")
    @Field("businessKeyName")
    private String businessKeyName;

    @Schema(description = "业务标识值")
    @Indexed
    @Field("businessKeyValue")
    private String businessKeyValue;

    @Schema(description = "业务对象名称")
    @Indexed
    @Field("businessObjectName")
    private String businessObjectName;

    @Schema(description = "工作流上下文")
    @Field("contextData")
    private Map<String, Object> contextData;

    @Schema(description = "状态：CREATING/RUNNING/SUCCESS/FAILED/CANCELED")
    @Indexed
    @Field("status")
    private String status;

    @Schema(description = "当前节点编码")
    @Field("currentNodeKey")
    private String currentNodeKey;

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
