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

/**
 * 订单实例任务数据 MongoDB 文档
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Document(collection = "order_instance_task_data")
@Schema(description = "订单实例任务数据")
public class OrderInstanceTaskDataDocument extends Entity<Long> implements Serializable {

    private static final long serialVersionUID = 2887695200062260749L;

    @Schema(description = "租户ID")
    @Indexed
    @Field("tenantId")
    private String tenantId;

    @Schema(description = "订单实例任务ID")
    @Indexed
    @Field("orderInstanceTaskId")
    private Long orderInstanceTaskId;

    @Schema(description = "任务实例ID")
    @Indexed
    @Field("taskInstanceId")
    private Long taskInstanceId;
}
