package org.apollo.data.gateway.infrastructure.framework.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestSchema;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationData;

import java.io.Serializable;

/**
 * <p>
 * 应用API数据信息
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@ApiModel(value = "ApplicationAPIData对象", description = "应用API数据信息")
public class ApplicationAPIData implements Serializable {

    private static final long serialVersionUID = 5948347480330571887L;
    @ApiModelProperty(value = "应用数据信息")
    private ApplicationData applicationData;

    @ApiModelProperty(value = "API接口定义")
    private Api api;

    @ApiModelProperty(value = "API请求体结构定义")
    private ApiRequestSchema schema;

}
