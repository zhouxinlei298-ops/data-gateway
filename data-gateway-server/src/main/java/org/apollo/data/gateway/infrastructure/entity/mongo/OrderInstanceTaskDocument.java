package org.apollo.data.gateway.infrastructure.entity.mongo;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import com.github.sparkzxl.mongodb.entity.Entity;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单实例任务 MongoDB 文档
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Document(collection = "order_instance_task")
@Schema(description = "订单实例任务")
public class OrderInstanceTaskDocument extends Entity<Long> implements Serializable {

    private static final long serialVersionUID = 8459988089038056405L;

    @Schema(description = "租户ID")
    @Indexed
    @Field("tenantId")
    private String tenantId;

    @Schema(description = "订单实例ID")
    @Indexed
    @Field("orderInstanceId")
    private Long orderInstanceId;

    @Schema(description = "任务类型：1-开始任务，2-普通任务，3-结束任务")
    @Field("taskType")
    private Integer taskType;

    @Schema(description = "任务编码")
    @Field("taskCode")
    private String taskCode;

    @Schema(description = "任务名称")
    @Field("taskName")
    private String taskName;

    @Schema(description = "排序")
    @Field("sort")
    private Integer sort;

    @Schema(description = "任务评论")
    @Field("taskComment")
    private String taskComment;

    @Schema(description = "完成时间")
    @Field("finishTime")
    private LocalDateTime finishTime;

    @Schema(description = "任务状态：1-待处理，2-处理中，3-成功，4-失败")
    @Field("taskStatus")
    private Integer taskStatus;
}
