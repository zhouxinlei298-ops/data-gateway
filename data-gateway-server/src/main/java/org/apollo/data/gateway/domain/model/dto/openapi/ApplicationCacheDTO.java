package org.apollo.data.gateway.domain.model.dto.openapi;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 应用缓存DTO对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2022-12-06
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "ApplicationCacheDTO", description = "应用缓存DTO对象")
public class ApplicationCacheDTO implements Serializable {

    private static final long serialVersionUID = 5155829581652675564L;
    @ApiModelProperty("key")
    private String key;

}
