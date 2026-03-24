package org.apollo.data.gateway.domain.model.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 推送结果VO
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Data
@ApiModel(description = "推送结果VO")
public class AlarmPushResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("是否成功")
    private Boolean success;

    @ApiModelProperty("错误信息")
    private String errorMessage;

    @ApiModelProperty("耗时（毫秒）")
    private Long consumingTime;
}
