package org.apollo.data.gateway.infrastructure.framework.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * API字段映射
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@ApiModel(value = "DataFieldMapping对象", description = "API字段映射")
public class DataFieldMapping implements Serializable {

    private static final long serialVersionUID = 4118640620830402005L;
    @ApiModelProperty("参数编码")
    private String paramCode;

    @ApiModelProperty("参数路径（JSONPath格式）")
    private String paramPath;

    @ApiModelProperty("参数类型：STRING、NUMBER、BOOLEAN、BIG_DECIMAL、LOCAL_DATE、LOCAL_DATE_TIME等")
    private String paramType;

    @ApiModelProperty("是否必填")
    private Boolean required;

    @ApiModelProperty("默认值")
    private String defaultValue;

}
