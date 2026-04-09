package org.apollo.data.gateway.infrastructure.entity.mongo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.phoenix.mongodb.entity.Entity;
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
@ApiModel(value = "OrderInstanceTaskDocument", description = "订单实例任务")
public class OrderInstanceTaskDocument extends Entity<Long> implements Serializable {

    private static final long serialVersionUID = 8459988089038056405L;

    @ApiModelProperty("租户ID")
    @Indexed
    @Field("tenantId")
    private String tenantId;

    @ApiModelProperty("订单实例ID")
    @Indexed
    @Field("orderInstanceId")
    private Long orderInstanceId;

    @ApiModelProperty("任务类型：1-开始任务，2-普通任务，3-结束任务")
    @Field("taskType")
    private Integer taskType;

    @ApiModelProperty("任务编码")
    @Field("taskCode")
    private String taskCode;

    @ApiModelProperty("任务名称")
    @Field("taskName")
    private String taskName;

    @ApiModelProperty("排序")
    @Field("sort")
    private Integer sort;

    @ApiModelProperty("任务评论")
    @Field("taskComment")
    private String taskComment;

    @ApiModelProperty("完成时间")
    @Field("finishTime")
    private LocalDateTime finishTime;

    @ApiModelProperty("任务状态：1-待处理，2-处理中，3-成功，4-失败")
    @Field("taskStatus")
    private Integer taskStatus;
}
