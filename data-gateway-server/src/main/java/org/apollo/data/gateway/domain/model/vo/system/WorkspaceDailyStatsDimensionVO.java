package org.apollo.data.gateway.domain.model.vo.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * description: 工作台每日统计维度VO对象
 *
 * @author zhouxinlei
 * @since 2026-06-17
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "工作台每日统计维度VO对象")
public class WorkspaceDailyStatsDimensionVO implements Serializable {

    private static final long serialVersionUID = 7277253911914011824L;

    @Schema(description = "维度编码")
    private String code;

    @Schema(description = "维度名称")
    private String name;

    @Schema(description = "总调用次数")
    private Long totalCount;

    @Schema(description = "成功次数")
    private Long successCount;

    @Schema(description = "失败次数")
    private Long failedCount;

    @Schema(description = "平均耗时（毫秒）")
    private Long avgDuration;

    @Schema(description = "最大耗时（毫秒）")
    private Long maxDuration;

    @Schema(description = "最小耗时（毫秒）")
    private Long minDuration;

    @Schema(description = "成功率")
    private BigDecimal successRate;

}
