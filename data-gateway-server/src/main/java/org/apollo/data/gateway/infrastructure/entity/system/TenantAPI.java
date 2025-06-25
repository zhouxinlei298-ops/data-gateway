package org.apollo.data.gateway.infrastructure.entity.system;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * description: 租户API
 *
 * @author charles.zhou
 * @since 2020-08-02 22:02:47
 */
@Data
public class TenantAPI implements Serializable {

    private static final long serialVersionUID = 5513769998541010820L;
    @ApiModelProperty("租户id")
    private String tenantId;

    @ApiModelProperty("API数量")
    private Integer apiCount;

}
