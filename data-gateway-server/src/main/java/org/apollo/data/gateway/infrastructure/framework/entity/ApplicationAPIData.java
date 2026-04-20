package org.apollo.data.gateway.infrastructure.framework.entity;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.gateway.common.entity.ApplicationData;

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
@Schema(description = "应用API数据信息")
public class ApplicationAPIData implements Serializable {

    private static final long serialVersionUID = 5948347480330571887L;
    @Schema(description = "应用数据信息")
    private ApplicationData applicationData;

    @Schema(description = "API接口定义")
    private Api api;

}
