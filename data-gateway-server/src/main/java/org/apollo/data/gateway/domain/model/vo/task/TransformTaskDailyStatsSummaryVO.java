package org.apollo.data.gateway.domain.model.vo.task;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * <p>
 * 数据转换任务执行累计统计VO对象（跨租户汇总）
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-12-03
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "数据转换任务执行累计统计VO对象")
public class TransformTaskDailyStatsSummaryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "请求次数合计")
    private Long totalCount;

    @Schema(description = "成功次数合计")
    private Long successCount;

    @Schema(description = "失败次数合计")
    private Long failedCount;

    @Schema(description = "覆盖任务数（去重）")
    private Integer taskCount;

    @Schema(description = "覆盖数据源应用数（去重）")
    private Integer sourceAppCount;

    @Schema(description = "统计截止日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate lastStatDate;
}
