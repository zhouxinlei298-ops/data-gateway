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

/**
 * 订单实例 MongoDB 文档
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Document(collection = "order_instance")
@ApiModel(value = "OrderInstanceDocument", description = "订单实例")
public class OrderInstanceDocument extends Entity<Long> implements Serializable {

    private static final long serialVersionUID = -5897018200567396767L;

    @ApiModelProperty("租户ID")
    @Indexed
    @Field("tenantId")
    private String tenantId;

    @ApiModelProperty("订单号")
    @Indexed
    @Field("orderNo")
    private String orderNo;

    @ApiModelProperty("订单名称")
    @Field("orderName")
    private String orderName;

    @ApiModelProperty("工作流定义key")
    @Field("workflowDefinitionKey")
    private String workflowDefinitionKey;

    @ApiModelProperty("工作流名称")
    @Field("workflowName")
    private String workflowName;

    @ApiModelProperty("订单状态：0-未完成，1-已完成")
    @Field("orderStatus")
    private Boolean orderStatus;

    @ApiModelProperty("状态：1-启用，0-禁用")
    @Field("status")
    private Boolean status;
}
