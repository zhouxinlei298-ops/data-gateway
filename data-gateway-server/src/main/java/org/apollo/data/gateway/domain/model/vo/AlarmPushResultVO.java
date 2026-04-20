package org.apollo.data.gateway.domain.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.Data;

import java.io.Serializable;

/**
 * 推送结果VO
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Data
@Schema(description = "推送结果VO")
public class AlarmPushResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "是否成功")
    private Boolean success;

    @Schema(description = "错误信息")
    private String errorMessage;

    @Schema(description = "耗时（毫秒）")
    private Long consumingTime;
}
