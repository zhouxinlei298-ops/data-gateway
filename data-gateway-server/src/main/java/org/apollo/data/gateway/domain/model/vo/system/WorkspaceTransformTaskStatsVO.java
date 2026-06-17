package org.apollo.data.gateway.domain.model.vo.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * description: 工作台数据转换任务统计VO对象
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
@Schema(description = "工作台数据转换任务统计VO对象")
public class WorkspaceTransformTaskStatsVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 2806096086176362040L;

    @Schema(description = "当月总调用次数")
    private Long monthTotalCount;

    @Schema(description = "当月成功次数")
    private Long monthSuccessCount;

    @Schema(description = "当月失败次数")
    private Long monthFailedCount;

    @Schema(description = "当月平均耗时（毫秒）")
    private Long monthAvgDuration;

    @Schema(description = "当月最大耗时（毫秒）")
    private Long monthMaxDuration;

    @Schema(description = "当月最小耗时（毫秒）")
    private Long monthMinDuration;

    @Schema(description = "当月成功率")
    private BigDecimal monthSuccessRate;

    @Schema(description = "当月任务维度统计")
    private List<WorkspaceDailyStatsDimensionVO> monthTaskStats;

    @Schema(description = "当月目标应用维度统计")
    private List<WorkspaceDailyStatsDimensionVO> monthAppStats;

}
